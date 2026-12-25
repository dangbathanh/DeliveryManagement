package com.project.delivery.auth.internal.service;

import com.project.delivery.auth.api.dto.response.AuthTokenResponse;
import com.project.delivery.auth.api.model.AccountTokenData;
import com.project.delivery.auth.internal.config.RefreshSessionPolicy;
import com.project.delivery.auth.internal.config.RefreshSessionRedisScriptConfig;
import com.project.delivery.auth.internal.model.RefreshTokenSession;
import com.project.delivery.core.config.RedisConfig;
import com.project.delivery.core.config.RedisScriptConfig;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.model.RedisCompareAndSetResult;
import com.project.delivery.core.security.AccessTokenRevocationService;
import com.project.delivery.core.security.JwtConfig;
import com.project.delivery.core.security.JwtTestConfigs;
import com.project.delivery.core.security.JwtTokenGenerator;
import com.project.delivery.core.security.JwtTokenParser;
import com.project.delivery.core.service.RedisService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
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

import java.security.Key;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
@SpringJUnitConfig(RefreshSessionRedisIntegrationTest.TestConfig.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class RefreshSessionRedisIntegrationTest {

    private static final String REDIS_PASSWORD = "test-password";
    private static final long ACCOUNT_ID = 42L;
    private static final String PREFIX = "customer:session:" + ACCOUNT_ID + ":";
    private static final String INDEX = "customer:sessions:" + ACCOUNT_ID;
    private static final String SHIPPER_PREFIX = "shipper:session:" + ACCOUNT_ID + ":";
    private static final String SHIPPER_INDEX = "shipper:sessions:" + ACCOUNT_ID;
    private static final Duration TTL = Duration.ofDays(7);
    private static final int THREADS = 8;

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
        registry.add("spring.data.redis.username", () -> "default");
        registry.add("spring.data.redis.password", () -> REDIS_PASSWORD);
        registry.add("spring.data.redis.database", () -> 0);
    }

    @Autowired private RefreshSessionRedisStore store;
    @Autowired private RedisService redisService;
    @Autowired private StringRedisTemplate redisTemplate;

    private final AccountTokenData account = new AccountTokenData(ACCOUNT_ID, Set.of());
    private JwtTokenParser parser;
    private AccessTokenRevocationService revocation;
    private RefreshSessionServiceImpl service;

    @BeforeEach
    void setUp() {
        redisTemplate.execute((RedisCallback<Void>) connection -> {
            connection.serverCommands().flushDb();
            return null;
        });

        JwtConfig config = JwtTestConfigs.jwtConfig();
        Key key = config.jwtSigningKey();
        parser = new JwtTokenParser(config, key);
        revocation = new AccessTokenRevocationService(redisTemplate, config);
        service = new RefreshSessionServiceImpl(
                new JwtTokenGenerator(config, key),
                parser,
                config,
                redisService,
                store,
                RefreshSessionPolicy.defaults(),
                revocation
        );
    }

    @Test
    void create_storesSessionUnderSidAndIndexesIt() {
        RefreshTokenSession session = session(UUID.randomUUID(), UUID.randomUUID());

        List<UUID> evicted = store.create(INDEX, PREFIX, session, TTL, 3);

        assertTrue(evicted.isEmpty());
        assertEquals(session.jti(), stored(PREFIX + session.sid()).orElseThrow().jti());
        assertEquals(Set.of(session.sid().toString()), indexMembers(INDEX));
        Long indexTtl = redisTemplate.getExpire(INDEX, TimeUnit.SECONDS);
        assertTrue(indexTtl != null && indexTtl > Duration.ofDays(6).toSeconds());
    }

    @Test
    void create_overLimit_evictsOldestLogin() {
        RefreshTokenSession oldest = session(UUID.randomUUID(), UUID.randomUUID(), Instant.now().minusSeconds(30));
        RefreshTokenSession middle = session(UUID.randomUUID(), UUID.randomUUID(), Instant.now().minusSeconds(20));
        RefreshTokenSession newest = session(UUID.randomUUID(), UUID.randomUUID(), Instant.now().minusSeconds(10));
        store.create(INDEX, PREFIX, middle, TTL, 2);
        store.create(INDEX, PREFIX, oldest, TTL, 2);

        List<UUID> evicted = store.create(INDEX, PREFIX, newest, TTL, 2);

        assertEquals(List.of(oldest.sid()), evicted);
        assertFalse(exists(PREFIX + oldest.sid()));
        assertTrue(exists(PREFIX + middle.sid()));
        assertTrue(exists(PREFIX + newest.sid()));
        assertEquals(Set.of(middle.sid().toString(), newest.sid().toString()), indexMembers(INDEX));
    }

    @Test
    void create_dropsIndexEntriesOfExpiredSessionsWithoutCountingThem() {
        redisTemplate.opsForZSet().add(INDEX, UUID.randomUUID().toString(), 1);
        redisTemplate.opsForZSet().add(INDEX, UUID.randomUUID().toString(), 2);
        RefreshTokenSession live = session(UUID.randomUUID(), UUID.randomUUID());
        store.create(INDEX, PREFIX, live, TTL, 2);
        RefreshTokenSession next = session(UUID.randomUUID(), UUID.randomUUID());

        List<UUID> evicted = store.create(INDEX, PREFIX, next, TTL, 2);

        assertTrue(evicted.isEmpty());
        assertEquals(Set.of(live.sid().toString(), next.sid().toString()), indexMembers(INDEX));
    }

    @Test
    void customerKeepsThreeDevices_fourthLoginLogsOutOldest() throws InterruptedException {
        String first = login(AccountType.CUSTOMER);
        Thread.sleep(5);
        String second = login(AccountType.CUSTOMER);
        Thread.sleep(5);
        String third = login(AccountType.CUSTOMER);
        Thread.sleep(5);
        String fourth = login(AccountType.CUSTOMER);

        assertRejected(AccountType.CUSTOMER, first);
        rotate(AccountType.CUSTOMER, second);
        rotate(AccountType.CUSTOMER, third);
        rotate(AccountType.CUSTOMER, fourth);
        assertEquals(3, indexMembers(INDEX).size());
    }

    @Test
    void shipperKeepsOneDevice_evictedDeviceDoesNotRevokeNewOne() {
        String oldDevice = login(AccountType.SHIPPER);
        String newDevice = login(AccountType.SHIPPER);

        assertRejected(AccountType.SHIPPER, oldDevice);

        rotate(AccountType.SHIPPER, newDevice);
        assertEquals(1, indexMembers(SHIPPER_INDEX).size());
    }

    @Test
    void compareAndSet_whenJtiMatches_replacesSessionAndResetsTtl() {
        UUID sid = UUID.randomUUID();
        UUID oldJti = UUID.randomUUID();
        UUID newJti = UUID.randomUUID();
        store.create(INDEX, PREFIX, session(sid, oldJti), Duration.ofMinutes(1), 3);

        RedisCompareAndSetResult result = store.compareAndSet(PREFIX + sid, INDEX, oldJti, session(sid, newJti), TTL);

        assertEquals(RedisCompareAndSetResult.UPDATED, result);
        assertEquals(newJti, stored(PREFIX + sid).orElseThrow().jti());
        Long ttlSeconds = redisTemplate.getExpire(PREFIX + sid, TimeUnit.SECONDS);
        assertTrue(ttlSeconds != null && ttlSeconds > Duration.ofDays(6).toSeconds());
        Long indexTtl = redisTemplate.getExpire(INDEX, TimeUnit.SECONDS);
        assertTrue(indexTtl != null && indexTtl > Duration.ofDays(6).toSeconds());
    }

    @Test
    void compareAndSet_whenJtiDiffers_keepsCurrentSession() {
        UUID sid = UUID.randomUUID();
        UUID currentJti = UUID.randomUUID();
        store.create(INDEX, PREFIX, session(sid, currentJti), TTL, 3);

        RedisCompareAndSetResult result = store.compareAndSet(
                PREFIX + sid, INDEX, UUID.randomUUID(), session(sid, UUID.randomUUID()), TTL);

        assertEquals(RedisCompareAndSetResult.MISMATCH, result);
        assertEquals(currentJti, stored(PREFIX + sid).orElseThrow().jti());
    }

    @Test
    void compareAndSet_whenSessionMissing_doesNotCreateOne() {
        UUID sid = UUID.randomUUID();

        RedisCompareAndSetResult result = store.compareAndSet(
                PREFIX + sid, INDEX, UUID.randomUUID(), session(sid, UUID.randomUUID()), TTL);

        assertEquals(RedisCompareAndSetResult.NOT_FOUND, result);
        assertFalse(exists(PREFIX + sid));
        assertTrue(indexMembers(INDEX).isEmpty());
    }

    @Test
    void deleteIfJtiMatches_deletesOnlyCurrentSessionAndItsIndexEntry() {
        UUID sid = UUID.randomUUID();
        UUID currentJti = UUID.randomUUID();
        store.create(INDEX, PREFIX, session(sid, currentJti), TTL, 3);

        assertFalse(store.deleteIfJtiMatches(PREFIX + sid, INDEX, sid, UUID.randomUUID()));
        assertTrue(exists(PREFIX + sid));

        assertTrue(store.deleteIfJtiMatches(PREFIX + sid, INDEX, sid, currentJti));
        assertFalse(exists(PREFIX + sid));
        assertTrue(indexMembers(INDEX).isEmpty());
    }

    @Test
    void reusingRotatedToken_revokesThatDeviceOnly() {
        String deviceA = login(AccountType.CUSTOMER);
        String deviceB = login(AccountType.CUSTOMER);
        String rotatedA = rotate(AccountType.CUSTOMER, deviceA);

        BusinessException reuse = assertThrows(BusinessException.class,
                () -> service.rotateSession(AccountType.CUSTOMER, deviceA, account));
        assertEquals(ErrorCode.TOKEN_INVALID, reuse.getCode());

        assertRejected(AccountType.CUSTOMER, rotatedA);
        rotate(AccountType.CUSTOMER, deviceB);
        assertEquals(1, indexMembers(INDEX).size());
    }

    @Test
    void logout_endsOnlyThatDevice() {
        String deviceA = login(AccountType.CUSTOMER);
        String deviceB = login(AccountType.CUSTOMER);

        service.revokeSession(AccountType.CUSTOMER, deviceA);

        assertRejected(AccountType.CUSTOMER, deviceA);
        rotate(AccountType.CUSTOMER, deviceB);
    }

    @Test
    void revokeAllSessions_endsEveryDevice() {
        String deviceA = login(AccountType.CUSTOMER);
        String deviceB = login(AccountType.CUSTOMER);

        service.revokeAllSessions(AccountType.CUSTOMER, ACCOUNT_ID);

        assertRejected(AccountType.CUSTOMER, deviceA);
        assertRejected(AccountType.CUSTOMER, deviceB);
        assertFalse(exists(INDEX));
        assertTrue(sessionKeys(PREFIX).isEmpty());
    }

    @Test
    void concurrentRotationWithSameRefreshToken_atMostOneSucceeds() throws Exception {
        String refreshToken = login(AccountType.CUSTOMER);
        String key = sessionKey(refreshToken);

        List<Object> outcomes = runConcurrently(
                () -> service.rotateSession(AccountType.CUSTOMER, refreshToken, account));

        List<AuthTokenResponse> winners = outcomes.stream()
                .filter(AuthTokenResponse.class::isInstance)
                .map(AuthTokenResponse.class::cast)
                .toList();
        assertTrue(winners.size() <= 1, "at most one rotation may win");
        outcomes.stream()
                .filter(outcome -> !(outcome instanceof AuthTokenResponse))
                .forEach(outcome -> assertInstanceOf(BusinessException.class, outcome));

        if (stored(key).isPresent()) {
            assertEquals(1, winners.size());
            rotate(AccountType.CUSTOMER, winners.getFirst().refreshToken());
        }
    }

    @Test
    void concurrentLogins_neverExceedLimit() throws Exception {
        runConcurrently(() -> service.createSession(AccountType.CUSTOMER, account));

        Set<String> members = indexMembers(INDEX);
        assertEquals(3, members.size());
        assertEquals(3, sessionKeys(PREFIX).size());
        members.forEach(sid -> assertTrue(exists(PREFIX + sid)));
    }

    @Test
    void concurrentShipperLogins_keepExactlyOneSession() throws Exception {
        runConcurrently(() -> service.createSession(AccountType.SHIPPER, account));

        assertEquals(1, indexMembers(SHIPPER_INDEX).size());
        assertEquals(1, sessionKeys(SHIPPER_PREFIX).size());
    }

    @Test
    void logout_revokesAccessTokensOfThatDeviceOnly() {
        AuthTokenResponse deviceA = service.createSession(AccountType.CUSTOMER, account);
        AuthTokenResponse deviceB = service.createSession(AccountType.CUSTOMER, account);

        service.revokeSession(AccountType.CUSTOMER, deviceA.refreshToken());

        assertTrue(revocation.isRevoked(parser.parseAccessToken(deviceA.accessToken())));
        assertFalse(revocation.isRevoked(parser.parseAccessToken(deviceB.accessToken())));
        Long ttl = redisTemplate.getExpire(
                "customer:revoked-session:" + parser.parseAccessToken(deviceA.accessToken()).sid(),
                TimeUnit.SECONDS
        );
        assertTrue(ttl != null && ttl > 0 && ttl <= Duration.ofMinutes(16).toSeconds());
    }

    @Test
    void evictedDevice_hasItsAccessTokensRevoked() {
        AuthTokenResponse oldDevice = service.createSession(AccountType.SHIPPER, account);
        AuthTokenResponse newDevice = service.createSession(AccountType.SHIPPER, account);

        assertTrue(revocation.isRevoked(parser.parseAccessToken(oldDevice.accessToken())));
        assertFalse(revocation.isRevoked(parser.parseAccessToken(newDevice.accessToken())));
    }

    @Test
    void reuse_revokesAccessTokensOfThatDevice() {
        String first = login(AccountType.CUSTOMER);
        AuthTokenResponse rotated = service.rotateSession(AccountType.CUSTOMER, first, account);

        assertRejected(AccountType.CUSTOMER, first);

        assertTrue(revocation.isRevoked(parser.parseAccessToken(rotated.accessToken())));
    }

    @Test
    void revokeAllSessions_revokesAccessTokensIssuedBefore() throws InterruptedException {
        AuthTokenResponse before = service.createSession(AccountType.CUSTOMER, account);

        service.revokeAllSessions(AccountType.CUSTOMER, ACCOUNT_ID);
        Thread.sleep(1100);
        AuthTokenResponse after = service.createSession(AccountType.CUSTOMER, account);

        assertTrue(revocation.isRevoked(parser.parseAccessToken(before.accessToken())));
        assertFalse(revocation.isRevoked(parser.parseAccessToken(after.accessToken())));
    }

    private String login(AccountType accountType) {
        return service.createSession(accountType, account).refreshToken();
    }

    private String rotate(AccountType accountType, String refreshToken) {
        return service.rotateSession(accountType, refreshToken, account).refreshToken();
    }

    private void assertRejected(AccountType accountType, String refreshToken) {
        assertThrows(BusinessException.class,
                () -> service.rotateSession(accountType, refreshToken, account));
    }

    private String sessionKey(String refreshToken) {
        return PREFIX + parser.parseRefreshToken(refreshToken).sid();
    }

    private Optional<RefreshTokenSession> stored(String key) {
        return redisService.get(key, RefreshTokenSession.class);
    }

    private boolean exists(String key) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    private Set<String> indexMembers(String indexKey) {
        Set<String> members = redisTemplate.opsForZSet().range(indexKey, 0, -1);
        return members == null ? Set.of() : members;
    }

    private Set<String> sessionKeys(String prefix) {
        Set<String> keys = redisTemplate.keys(prefix + "*");
        return keys == null ? Set.of() : keys;
    }

    private static RefreshTokenSession session(UUID sid, UUID jti) {
        return session(sid, jti, Instant.now());
    }

    private static RefreshTokenSession session(UUID sid, UUID jti, Instant authenticatedAt) {
        return new RefreshTokenSession(sid, jti, authenticatedAt, authenticatedAt);
    }

    private List<Object> runConcurrently(Callable<?> task) throws Exception {
        CyclicBarrier barrier = new CyclicBarrier(THREADS);
        ExecutorService executor = Executors.newFixedThreadPool(THREADS);

        try {
            List<Future<Object>> futures = new ArrayList<>();
            for (int i = 0; i < THREADS; i++) {
                futures.add(executor.submit(() -> {
                    barrier.await(5, TimeUnit.SECONDS);
                    try {
                        return task.call();
                    } catch (Exception exception) {
                        return exception;
                    }
                }));
            }

            List<Object> outcomes = new ArrayList<>();
            for (Future<Object> future : futures) {
                outcomes.add(future.get(10, TimeUnit.SECONDS));
            }
            return outcomes;
        } finally {
            executor.shutdownNow();
        }
    }

    @Configuration(proxyBeanMethods = false)
    @Import({
            RedisConfig.class,
            RedisScriptConfig.class,
            RedisService.class,
            RefreshSessionRedisScriptConfig.class,
            RefreshSessionRedisStore.class
    })
    @ComponentScan(
            basePackages = "com.project.delivery.core.service",
            useDefaultFilters = false,
            includeFilters = @ComponentScan.Filter(
                    type = FilterType.REGEX,
                    pattern = "com\\.project\\.delivery\\.core\\.service\\.RedisJsonCodec"
            )
    )
    static class TestConfig {

        @Bean
        ObjectMapper objectMapper() {
            return JsonMapper.builder().findAndAddModules().build();
        }

        @Bean
        StringRedisTemplate stringRedisTemplate(RedisConnectionFactory connectionFactory) {
            StringRedisTemplate template = new StringRedisTemplate();
            template.setConnectionFactory(connectionFactory);
            template.afterPropertiesSet();
            return template;
        }
    }
}
