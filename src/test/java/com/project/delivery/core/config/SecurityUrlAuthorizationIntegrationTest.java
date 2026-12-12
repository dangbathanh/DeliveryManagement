package com.project.delivery.core.config;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.security.JwtTokenGenerator;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mariadb.MariaDBContainer;
import org.testcontainers.utility.DockerImageName;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityUrlAuthorizationIntegrationTest {

    private static final String CONTEXT_PATH = "/api/v1";
    private static final String REDIS_PASSWORD = "test-redis-password";

    @Container
    @ServiceConnection
    static final MariaDBContainer MARIA_DB = new MariaDBContainer("mariadb:11.8");

    @SuppressWarnings("resource")
    @Container
    static final GenericContainer<?> REDIS =
            new GenericContainer<>(DockerImageName.parse("redis:7.4-alpine"))
                    .withExposedPorts(6379)
                    .withCommand("redis-server", "--requirepass", REDIS_PASSWORD);

    @DynamicPropertySource
    static void redisProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
        registry.add("spring.data.redis.password", () -> REDIS_PASSWORD);
    }

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenGenerator jwtTokenGenerator;

    @Test
    void protectedUrlWithoutToken_isUnauthorized() throws Exception {
        perform("/customer/profile", null).andExpect(status().isUnauthorized());
    }

    @Test
    void shipperTokenOnCustomerUrl_isForbidden() throws Exception {
        perform("/customer/profile", accessToken(AccountType.SHIPPER)).andExpect(status().isForbidden());
    }

    @Test
    void shipperTokenOnReceiverUrl_isForbidden() throws Exception {
        perform("/receiver/orders", accessToken(AccountType.SHIPPER)).andExpect(status().isForbidden());
    }

    @Test
    void customerTokenOnShipperUrl_isForbidden() throws Exception {
        perform("/shipper/wallet", accessToken(AccountType.CUSTOMER)).andExpect(status().isForbidden());
    }

    @Test
    void customerTokenOnAdminUrl_isForbidden() throws Exception {
        perform("/admin/accounts", accessToken(AccountType.CUSTOMER)).andExpect(status().isForbidden());
    }

    @Test
    void adminTokenOnNotificationUrl_isForbidden() throws Exception {
        perform("/notifications", accessToken(AccountType.ADMIN)).andExpect(status().isForbidden());
    }

    @Test
    void undeclaredPrefix_isDeniedEvenWhenAuthenticated() throws Exception {
        perform("/internal/anything", accessToken(AccountType.CUSTOMER)).andExpect(status().isForbidden());
    }

    @Test
    void customerTokenOnNotificationUrl_passesUrlAuthorization() throws Exception {
        int status = perform("/notifications", accessToken(AccountType.CUSTOMER))
                .andReturn().getResponse().getStatus();

        assertNotEquals(401, status);
        assertNotEquals(403, status);
    }

    @Test
    void refreshTokenUsedAsBearer_isUnauthorized() throws Exception {
        String refreshToken = jwtTokenGenerator.generateRefreshToken(
                42L, AccountType.CUSTOMER, UUID.randomUUID(), UUID.randomUUID(), Instant.now());

        perform("/customer/profile", refreshToken).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenSignedWithForeignKey_isUnauthorized() throws Exception {
        String forged = Jwts.builder()
                .issuer("delivery-api")
                .audience().add("delivery-api").and()
                .subject("42")
                .id(UUID.randomUUID().toString())
                .claim("accountType", "CUSTOMER")
                .claim("tokenType", "ACCESS")
                .expiration(Date.from(Instant.now().plus(5, ChronoUnit.MINUTES)))
                .signWith(Keys.hmacShaKeyFor(
                        "attacker-signing-key-0123456789abcdef".getBytes(StandardCharsets.UTF_8)))
                .compact();

        perform("/customer/profile", forged).andExpect(status().isUnauthorized());
    }

    private String accessToken(AccountType accountType) {
        return jwtTokenGenerator.generateAccessToken(42L, accountType, Set.of(), UUID.randomUUID(), Instant.now());
    }

    private ResultActions perform(String path, String bearerToken) throws Exception {
        var request = get(CONTEXT_PATH + path).contextPath(CONTEXT_PATH);

        if (bearerToken != null) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken);
        }

        return mockMvc.perform(request);
    }
}
