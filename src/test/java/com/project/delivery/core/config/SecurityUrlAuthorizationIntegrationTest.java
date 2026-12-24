package com.project.delivery.core.config;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.security.AccessTokenRevocationService;
import com.project.delivery.core.security.KeycloakTestIssuer;
import org.junit.jupiter.api.AfterAll;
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

import java.time.Instant;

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

    private static final KeycloakTestIssuer KEYCLOAK = KeycloakTestIssuer.start();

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
    static void dynamicProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
        registry.add("spring.data.redis.password", () -> REDIS_PASSWORD);
        registry.add("app.keycloak.base-url", KEYCLOAK::baseUrl);
    }

    @Autowired private MockMvc mockMvc;
    @Autowired private AccessTokenRevocationService accessTokenRevocationService;

    @AfterAll
    static void stopKeycloak() {
        KEYCLOAK.stop();
    }

    @Test
    void protectedUrlWithoutToken_isUnauthorized() throws Exception {
        perform("/customer/profile", null).andExpect(status().isUnauthorized());
    }

    @Test
    void shipperTokenOnCustomerUrl_isForbidden() throws Exception {
        perform("/customer/profile", accessToken(AccountType.SHIPPER)).andExpect(status().isForbidden());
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
    void revokedToken_isUnauthorized() throws Exception {
        String token = KEYCLOAK.accessToken(AccountType.CUSTOMER, 77L);
        accessTokenRevocationService.revokeIssuedBefore(AccountType.CUSTOMER, 77L, Instant.now());

        perform("/customer/profile", token).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenSignedWithForeignKey_isUnauthorized() throws Exception {
        String forged = KEYCLOAK.sign(
                AccountType.SHIPPER,
                KEYCLOAK.claims(AccountType.CUSTOMER, 42L).build()
        );

        perform("/customer/profile", forged).andExpect(status().isUnauthorized());
    }

    @Test
    void removedLoginUrl_isNoLongerPublic() throws Exception {
        perform("/customer/auth/login", null).andExpect(status().isUnauthorized());
    }

    private String accessToken(AccountType accountType) {
        return KEYCLOAK.accessToken(accountType, 42L);
    }

    private ResultActions perform(String path, String bearerToken) throws Exception {
        var request = get(CONTEXT_PATH + path).contextPath(CONTEXT_PATH);

        if (bearerToken != null) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken);
        }

        return mockMvc.perform(request);
    }
}
