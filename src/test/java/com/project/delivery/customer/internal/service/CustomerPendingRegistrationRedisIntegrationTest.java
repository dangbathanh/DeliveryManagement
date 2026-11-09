package com.project.delivery.customer.internal.service;

import com.project.delivery.core.config.RedisConfig;
import com.project.delivery.core.config.RedisScriptConfig;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.security.SecureTokenGenerator;
import com.project.delivery.core.service.RedisService;
import com.project.delivery.customer.internal.constant.CustomerRegistrationErrorCode;
import com.project.delivery.customer.internal.model.CustomerPendingRegistration;
import com.project.delivery.customer.internal.model.CustomerRegistrationData;
import com.project.delivery.customer.internal.model.CustomerRegistrationVerificationStatus;
import com.project.delivery.customer.internal.model.PendingRegistrationWriteResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static com.project.delivery.core.constant.BaseConstant.REGISTER_SESSION_TTL;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
@SpringJUnitConfig(
        CustomerPendingRegistrationRedisIntegrationTest.TestConfig.class
)
@DirtiesContext(
        classMode = DirtiesContext.ClassMode.AFTER_CLASS
)
class CustomerPendingRegistrationRedisIntegrationTest {

    private static final String REDIS_PASSWORD =
            "test-password";

    private static final String EMAIL =
            "customer@example.com";

    private static final String KEY =
            "registration:customer:" + EMAIL;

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
    private CustomerPendingRegistrationService service;

    @Autowired
    private RedisService redisService;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private BarrierPasswordEncoder passwordEncoder;

    @Autowired
    private BarrierSecureTokenGenerator tokenGenerator;

    @BeforeEach
    void setUp() {
        redisTemplate.delete(KEY);
        passwordEncoder.reset();
        tokenGenerator.reset();
    }

    @AfterEach
    void tearDown() {
        redisTemplate.delete(KEY);
    }

    @Test
    void createOrUpdate_whenPendingDoesNotExist_persistsJsonWithTtl() {
        // Act
        PendingRegistrationWriteResult result =
                service.createOrUpdate(
                        EMAIL,
                        registrationData(
                                "0901234567",
                                "customer-name"
                        )
                );

        // Assert
        CustomerPendingRegistration stored =
                redisService.get(
                        KEY,
                        CustomerPendingRegistration.class
                ).orElseThrow();

        Long ttlMillis = redisTemplate.getExpire(
                KEY,
                TimeUnit.MILLISECONDS
        );

        assertAll(
                () -> assertTrue(result.created()),
                () -> assertNotNull(result.rawOtp()),
                () -> assertEquals(
                        result.pending(),
                        stored
                ),
                () -> assertNotNull(ttlMillis),
                () -> assertTrue(ttlMillis > 0),
                () -> assertTrue(
                        ttlMillis <= REGISTER_SESSION_TTL.toMillis()
                )
        );
    }

    @Test
    void createOrUpdate_whenTwoRequestsRunConcurrently_createsOnlyOnePending() throws Exception {
        // Arrange
        tokenGenerator.synchronizeNextCalls();

        CustomerRegistrationData firstData =
                registrationData(
                        "0901111111",
                        "first-customer"
                );

        CustomerRegistrationData secondData =
                registrationData(
                        "0902222222",
                        "second-customer"
                );

        // Act
        List<Attempt<PendingRegistrationWriteResult>> attempts =
                runConcurrently(
                        () -> service.createOrUpdate(
                                EMAIL,
                                firstData
                        ),
                        () -> service.createOrUpdate(
                                EMAIL,
                                secondData
                        )
                );

        // Assert
        assertTrue(
                attempts.stream()
                        .allMatch(attempt -> attempt.error() == null)
        );

        List<PendingRegistrationWriteResult> results =
                attempts.stream()
                        .map(Attempt::value)
                        .toList();

        long createdCount = results.stream()
                .filter(PendingRegistrationWriteResult::created)
                .count();

        long updatedCount = results.stream()
                .filter(result -> !result.created())
                .count();

        PendingRegistrationWriteResult updatedResult =
                results.stream()
                        .filter(result -> !result.created())
                        .findFirst()
                        .orElseThrow();

        CustomerPendingRegistration stored =
                redisService.get(
                        KEY,
                        CustomerPendingRegistration.class
                ).orElseThrow();

        assertAll(
                () -> assertEquals(1L, createdCount),
                () -> assertEquals(1L, updatedCount),
                () -> assertNotNull(
                        results.stream()
                                .filter(
                                        PendingRegistrationWriteResult::created
                                )
                                .findFirst()
                                .orElseThrow()
                                .rawOtp()
                ),
                () -> assertNull(updatedResult.rawOtp()),
                () -> assertEquals(
                        updatedResult.pending(),
                        stored
                )
        );
    }

    @Test
    void claimVerification_whenTwoCorrectRequestsRunConcurrently_allowsOnlyOneClaim()
            throws Exception {
        // Arrange
        PendingRegistrationWriteResult created =
                service.createOrUpdate(
                        EMAIL,
                        registrationData(
                                "0901234567",
                                "customer-name"
                        )
                );

        passwordEncoder.synchronizeNextMatches();

        // Act
        List<Attempt<CustomerPendingRegistration>> attempts =
                runConcurrently(
                        () -> service.claimVerification(
                                EMAIL,
                                created.rawOtp()
                        ),
                        () -> service.claimVerification(
                                EMAIL,
                                created.rawOtp()
                        )
                );

        // Assert
        long successCount = attempts.stream()
                .filter(attempt -> attempt.error() == null)
                .count();

        List<Throwable> failures = attempts.stream()
                .map(Attempt::error)
                .filter(Objects::nonNull)
                .toList();

        assertEquals(1L, successCount);
        assertEquals(1, failures.size());

        BusinessException failure =
                assertInstanceOf(
                        BusinessException.class,
                        failures.getFirst()
                );

        CustomerPendingRegistration stored =
                redisService.get(
                        KEY,
                        CustomerPendingRegistration.class
                ).orElseThrow();

        assertAll(
                () -> assertEquals(
                        CustomerRegistrationErrorCode
                                .VERIFICATION_IN_PROGRESS,
                        failure.getCode()
                ),
                () -> assertEquals(
                        CustomerRegistrationVerificationStatus.VERIFYING,
                        stored.verificationState().status()
                )
        );
    }

    @Test
    void claimVerification_whenTwoWrongRequestsRunConcurrently_doesNotLoseAttemptCount()
            throws Exception {
        // Arrange
        service.createOrUpdate(
                EMAIL,
                registrationData(
                        "0901234567",
                        "customer-name"
                )
        );

        passwordEncoder.synchronizeNextMatches();

        // Act
        List<Attempt<CustomerPendingRegistration>> attempts =
                runConcurrently(
                        () -> service.claimVerification(
                                EMAIL,
                                "wrong-otp"
                        ),
                        () -> service.claimVerification(
                                EMAIL,
                                "wrong-otp"
                        )
                );

        // Assert
        for (Attempt<CustomerPendingRegistration> attempt
                : attempts) {
            BusinessException exception =
                    assertInstanceOf(
                            BusinessException.class,
                            attempt.error()
                    );

            assertEquals(
                    CustomerRegistrationErrorCode.OTP_INVALID,
                    exception.getCode()
            );
        }

        CustomerPendingRegistration stored =
                redisService.get(
                        KEY,
                        CustomerPendingRegistration.class
                ).orElseThrow();

        assertAll(
                () -> assertEquals(
                        2,
                        stored.verificationState().attemptCount()
                ),
                () -> assertEquals(
                        CustomerRegistrationVerificationStatus.PENDING,
                        stored.verificationState().status()
                )
        );
    }

    @Test
    void consume_whenRedisContainsNewerSnapshot_doesNotDeleteNewerState() {
        // Arrange
        PendingRegistrationWriteResult created =
                service.createOrUpdate(
                        EMAIL,
                        registrationData(
                                "0901234567",
                                "customer-name"
                        )
                );

        CustomerPendingRegistration claimed =
                service.claimVerification(
                        EMAIL,
                        created.rawOtp()
                );

        CustomerPendingRegistration newerState =
                claimed.releaseVerificationClaim()
                        .updateRegistrationData(
                                registrationData(
                                        "0909999999",
                                        "newer-customer"
                                )
                        );

        redisService.set(
                KEY,
                newerState,
                Duration.ofMinutes(5)
        );

        // Act
        service.consume(claimed);

        // Assert
        CustomerPendingRegistration stored =
                redisService.get(
                        KEY,
                        CustomerPendingRegistration.class
                ).orElseThrow();

        assertEquals(newerState, stored);
    }

    private CustomerRegistrationData registrationData(
            String phoneNumber,
            String username
    ) {
        return new CustomerRegistrationData(
                phoneNumber,
                username,
                "encoded-password"
        );
    }

    private <T> List<Attempt<T>> runConcurrently(
            Callable<T> firstTask,
            Callable<T> secondTask
    ) throws Exception {
        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready =
                new CountDownLatch(2);

        CountDownLatch start =
                new CountDownLatch(1);

        try {
            Future<Attempt<T>> firstFuture =
                    executor.submit(
                            concurrentTask(
                                    firstTask,
                                    ready,
                                    start
                            )
                    );

            Future<Attempt<T>> secondFuture =
                    executor.submit(
                            concurrentTask(
                                    secondTask,
                                    ready,
                                    start
                            )
                    );

            assertTrue(
                    ready.await(
                            5,
                            TimeUnit.SECONDS
                    )
            );

            start.countDown();

            return List.of(
                    firstFuture.get(
                            10,
                            TimeUnit.SECONDS
                    ),
                    secondFuture.get(
                            10,
                            TimeUnit.SECONDS
                    )
            );
        } finally {
            executor.shutdownNow();
        }
    }

    private <T> Callable<Attempt<T>> concurrentTask(
            Callable<T> task,
            CountDownLatch ready,
            CountDownLatch start
    ) {
        return () -> {
            ready.countDown();

            try {
                if (!start.await(
                        5,
                        TimeUnit.SECONDS
                )) {
                    throw new IllegalStateException(
                            "Concurrent test start timed out"
                    );
                }

                return Attempt.success(task.call());
            } catch (Throwable throwable) {
                return Attempt.failure(throwable);
            }
        };
    }

    private record Attempt<T>(
            T value,
            Throwable error
    ) {

        static <T> Attempt<T> success(T value) {
            return new Attempt<>(value, null);
        }

        static <T> Attempt<T> failure(
                Throwable error
        ) {
            return new Attempt<>(null, error);
        }
    }

    @Configuration(proxyBeanMethods = false)
    @Import({
            RedisConfig.class,
            RedisScriptConfig.class,
            RedisService.class,
            CustomerPendingRegistrationService.class
    })
    @ComponentScan(
            basePackages =
                    "com.project.order_and_delivery_management.core.service",
            useDefaultFilters = false,
            includeFilters = @ComponentScan.Filter(
                    type = FilterType.REGEX,
                    pattern =
                            "com\\.project\\.order_and_delivery_management"
                                    + "\\.core\\.service\\.RedisJsonCodec"
            )
    )
    static class TestConfig {

        @Bean
        ObjectMapper objectMapper() {
            return JsonMapper.builder()
                    .findAndAddModules()
                    .build();
        }

        @Bean
        StringRedisTemplate stringRedisTemplate(
                RedisConnectionFactory connectionFactory
        ) {
            StringRedisTemplate template =
                    new StringRedisTemplate();

            template.setConnectionFactory(
                    connectionFactory
            );

            template.afterPropertiesSet();
            return template;
        }

        @Bean
        BarrierPasswordEncoder passwordEncoder() {
            return new BarrierPasswordEncoder();
        }

        @Bean
        BarrierSecureTokenGenerator secureTokenGenerator() {
            return new BarrierSecureTokenGenerator();
        }
    }

    static final class BarrierPasswordEncoder
            implements PasswordEncoder {

        private final AtomicReference<CyclicBarrier> matchBarrier =
                new AtomicReference<>();

        @Override
        public String encode(CharSequence rawPassword) {
            return "encoded:" + rawPassword;
        }

        @Override
        public boolean matches(
                CharSequence rawPassword,
                String encodedPassword
        ) {
            awaitBarrier(matchBarrier);

            assert encodedPassword != null;
            return encodedPassword.equals(
                    encode(rawPassword)
            );
        }

        void synchronizeNextMatches() {
            matchBarrier.set(
                    new CyclicBarrier(2)
            );
        }

        void reset() {
            matchBarrier.set(null);
        }
    }

    static final class BarrierSecureTokenGenerator
            extends SecureTokenGenerator {

        private final AtomicInteger sequence =
                new AtomicInteger(100_000);

        private final AtomicReference<CyclicBarrier> generationBarrier =
                new AtomicReference<>();

        @Override
        public String generateSixDigitOtp() {
            awaitBarrier(generationBarrier);

            return "%06d".formatted(
                    sequence.getAndIncrement()
            );
        }

        void synchronizeNextCalls() {
            generationBarrier.set(
                    new CyclicBarrier(2)
            );
        }

        void reset() {
            generationBarrier.set(null);
        }
    }

    private static void awaitBarrier(
            AtomicReference<CyclicBarrier> barrierReference
    ) {
        CyclicBarrier barrier =
                barrierReference.get();

        if (barrier == null) {
            return;
        }

        try {
            barrier.await(
                    5,
                    TimeUnit.SECONDS
            );

            barrierReference.compareAndSet(
                    barrier,
                    null
            );
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Concurrent test barrier failed",
                    exception
            );
        }
    }
}