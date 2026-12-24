package com.project.delivery.shipper.internal.e2e;

import com.project.delivery.auth.api.model.CreateIdentityAccountCommand;
import com.project.delivery.auth.api.service.IdentityAccountService;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.api.model.ShipperOnlineStatus;
import com.project.delivery.core.service.RedisService;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.model.ShipperPendingRegistration;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import com.project.delivery.shipper.internal.util.ShipperRegistrationRedisKeyFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mariadb.MariaDBContainer;
import org.testcontainers.utility.DockerImageName;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.project.delivery.core.constant.BaseConstant.REGISTER_OTP_TTL;
import static com.project.delivery.core.constant.BaseConstant.REGISTER_RESEND_COOLDOWN;
import static com.project.delivery.core.constant.BaseConstant.REGISTER_SESSION_TTL;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "spring.jpa.hibernate.ddl-auto=validate",
                "spring.liquibase.enabled=true",
                "spring.task.scheduling.enabled=false",

                "spring.mail.host=localhost",
                "spring.mail.username=test-user",
                "spring.mail.password=test-password",
                "app.mail.from=no-reply@test.local",

                "app.keycloak.backend-client.client-secret=test-client-secret",
                "app.account-access.identity-sync.enabled=false",
                "app.account-access.suspension-expiry.enabled=false",

                "app.media-base-url=http://localhost:9000",
                "minio.endpoint=http://localhost:9000",
                "minio.public-endpoint=http://localhost:9000",
                "minio.access-key=test-access-key",
                "minio.secret-key=test-secret-key",
                "minio.bucket-name=test-bucket",

                "google.routes.base-url=http://localhost",
                "google.routes.api-key=test-api-key",
                "google.routes.timeout=1s",

                "payment.payos.client-id=test-client-id",
                "payment.payos.api-key=test-api-key",
                "payment.payos.checksum-key=test-checksum-key",
                "payment.payos.return-url=http://localhost/return",
                "payment.payos.cancel-url=http://localhost/cancel",

                "assignment.matching.enabled=false",
                "payment.reconciliation.enabled=false",
                "notification.firebase.enabled=false",
                "payout.enabled=false",
                "refund.enabled=false"
        }
)
@AutoConfigureMockMvc
@Import(
        ShipperRegistrationEndToEndTest.MailTestConfig.class
)
@DirtiesContext(
        classMode = DirtiesContext.ClassMode.AFTER_CLASS
)
class ShipperRegistrationEndToEndTest {

    private static final String CONTEXT_PATH =
            "/api/v1";

    private static final String AUTH_PATH =
            CONTEXT_PATH + "/shipper/auth";

    private static final String REDIS_PASSWORD =
            "test-redis-password";

    private static final String EMAIL =
            "shipper@example.com";

    private static final String PHONE_NUMBER =
            "0901234567";

    private static final String RAW_PASSWORD =
            "password123";

    private static final String KEYCLOAK_USER_ID =
            "0b7c1e0e-6a0f-4c55-9d55-8a3f5c1f0a11";

    private static final Pattern OTP_PATTERN =
            Pattern.compile("\\b(\\d{6})\\b");

    @Container
    @ServiceConnection
    static final MariaDBContainer MARIA_DB =
            new MariaDBContainer("mariadb:11.8")
                    .withDatabaseName("order_delivery_e2e")
                    .withUsername("test")
                    .withPassword("test");

    @SuppressWarnings("resource")
    @Container
    static final GenericContainer<?> REDIS =
            new GenericContainer<>(
                    DockerImageName.parse("redis:7.4-alpine")
            )
                    .withExposedPorts(6379)
                    .withCommand(
                            "redis-server",
                            "--requirepass",
                            REDIS_PASSWORD
                    );

    @DynamicPropertySource
    static void redisProperties(
            DynamicPropertyRegistry registry
    ) {
        registry.add(
                "spring.data.redis.host",
                REDIS::getHost
        );

        registry.add(
                "spring.data.redis.port",
                () -> REDIS.getMappedPort(6379)
        );

        registry.add(
                "spring.data.redis.username",
                () -> "default"
        );

        registry.add(
                "spring.data.redis.password",
                () -> REDIS_PASSWORD
        );

        registry.add(
                "spring.data.redis.database",
                () -> 0
        );
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ShipperRepository shipperRepository;

    @Autowired
    private RedisService redisService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JavaMailSender testJavaMailSender;

    @MockitoBean
    private IdentityAccountService identityAccountService;

    @BeforeEach
    void setUp() {
        reset(testJavaMailSender);
        when(identityAccountService.createDisabledAccount(
                any(CreateIdentityAccountCommand.class)
        )).thenReturn(KEYCLOAK_USER_ID);
    }

    @Test
    void registerAndVerifyOtp_createsLinkedKeycloakAccount()
            throws Exception {
        /*
         * Bước 1: gọi API đăng ký.
         */
        mockMvc.perform(
                        post(AUTH_PATH + "/register")
                                .contextPath(CONTEXT_PATH)
                                .contentType(MediaType.APPLICATION_JSON)
                                .header(
                                        HttpHeaders.ACCEPT_LANGUAGE,
                                        "en"
                                )
                                .content("""
                                        {
                                          "email": "shipper@example.com",
                                          "phoneNumber": "0901234567",
                                          "password": "password123"
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("2001"))
                .andExpect(jsonPath("$.message").value("Success"))
                .andExpect(
                        jsonPath("$.data.email")
                                .value(EMAIL)
                )
                .andExpect(
                        jsonPath(
                                "$.data.otpExpiresInSeconds",
                                allOf(
                                        greaterThan(0),
                                        lessThanOrEqualTo(
                                                (int) REGISTER_OTP_TTL
                                                        .toSeconds()
                                        )
                                )
                        )
                )
                .andExpect(
                        jsonPath(
                                "$.data.resendAvailableInSeconds",
                                allOf(
                                        greaterThanOrEqualTo(0),
                                        lessThanOrEqualTo(
                                                (int) REGISTER_RESEND_COOLDOWN
                                                        .toSeconds()
                                        )
                                )
                        )
                )
                .andExpect(
                        jsonPath(
                                "$.data.registrationSessionExpiresInSeconds",
                                allOf(
                                        greaterThan(0),
                                        lessThanOrEqualTo(
                                                (int) REGISTER_SESSION_TTL
                                                        .toSeconds()
                                        )
                                )
                        )
                );

        /*
         * Bước 2: kiểm tra email adapter đã gửi OTP.
         */
        ArgumentCaptor<SimpleMailMessage> mailCaptor =
                ArgumentCaptor.forClass(
                        SimpleMailMessage.class
                );

        verify(testJavaMailSender)
                .send(mailCaptor.capture());

        verifyNoMoreInteractions(testJavaMailSender);

        SimpleMailMessage sentMessage =
                mailCaptor.getValue();

        assertAll(
                () -> assertEquals(
                        "no-reply@test.local",
                        sentMessage.getFrom()
                ),
                () -> assertArrayEquals(
                        new String[]{EMAIL},
                        sentMessage.getTo()
                ),
                () -> assertEquals(
                        "Account registration OTP",
                        sentMessage.getSubject()
                ),
                () -> assertNotNull(sentMessage.getText())
        );

        String rawOtp =
                extractOtp(sentMessage.getText());

        /*
         * Bước 3: Redis có pending và chỉ giữ OTP hash.
         */
        String pendingKey =
                ShipperRegistrationRedisKeyFactory.pending(
                        EMAIL
                );

        ShipperPendingRegistration pending =
                redisService.get(
                        pendingKey,
                        ShipperPendingRegistration.class
                ).orElseThrow();

        assertAll(
                () -> assertEquals(
                        EMAIL,
                        pending.normalizedEmail()
                ),
                () -> assertEquals(
                        PHONE_NUMBER,
                        pending.registrationData().phoneNumber()
                ),
                () -> assertNotEquals(
                        rawOtp,
                        pending.verificationState().otpHash()
                ),
                () -> assertTrue(
                        passwordEncoder.matches(
                                rawOtp,
                                pending.verificationState().otpHash()
                        )
                )
        );

        /*
         * Bước 4: xác thực OTP.
         */
        mockMvc.perform(
                        post(AUTH_PATH + "/verify-otp")
                                .contextPath(CONTEXT_PATH)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "email": "%s",
                                          "otp": "%s",
                                          "password": "%s"
                                        }
                                        """.formatted(
                                        EMAIL,
                                        rawOtp,
                                        RAW_PASSWORD
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("2001"))
                .andExpect(jsonPath("$.message").value("Success"))
                /*
                 * ApiResponse dùng NON_NULL nên field data
                 * bị loại khỏi JSON khi giá trị là null.
                 */
                .andExpect(jsonPath("$.data").doesNotExist());

        /*
         * Bước 5: Shipper đã được commit vào MariaDB.
         */
        Shipper storedShipper =
                shipperRepository.findByEmail(EMAIL)
                        .orElseThrow();

        assertAll(
                () -> assertNotNull(
                        storedShipper.getId()
                ),
                () -> assertEquals(
                        EMAIL,
                        storedShipper.getEmail()
                ),
                () -> assertEquals(
                        PHONE_NUMBER,
                        storedShipper.getPhoneNumber()
                ),
                () -> assertEquals(
                        ShipperAccessStatus.ACTIVE,
                        storedShipper.getAccessStatus()
                ),
                () -> assertEquals(
                        ShipperOnboardingStatus.PENDING_PROFILE,
                        storedShipper.getOnboardingStatus()
                ),
                () -> assertEquals(
                        ShipperOnlineStatus.OFFLINE,
                        storedShipper.getOnlineStatus()
                ),
                () -> assertEquals(
                        KEYCLOAK_USER_ID,
                        storedShipper.getKeycloakUserId()
                ),
                () -> assertFalse(storedShipper.isKeycloakSyncPending()),
                () -> assertEquals(
                        1L,
                        shipperRepository.count()
                )
        );

        /*
         * Bước 6: pending đã bị consume.
         */
        assertFalse(
                redisService.exists(pendingKey)
        );

        verify(identityAccountService).synchronizeAccess(
                AccountType.SHIPPER,
                KEYCLOAK_USER_ID,
                storedShipper.getId(),
                true
        );
    }

    private String extractOtp(String body) {
        Matcher matcher =
                OTP_PATTERN.matcher(body);

        assertTrue(
                matcher.find(),
                "Registration email must contain a six-digit OTP"
        );

        return matcher.group(1);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class MailTestConfig {

        @Bean
        @Primary
        JavaMailSender testJavaMailSender() {
            return mock(JavaMailSender.class);
        }
    }
}



