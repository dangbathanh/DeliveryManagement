package com.project.delivery.auth.internal.service;

import com.project.delivery.auth.api.model.AccountTokenData;
import com.project.delivery.auth.internal.config.RefreshSessionPolicy;
import com.project.delivery.auth.internal.model.RefreshTokenSession;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.model.RedisCompareAndSetResult;
import com.project.delivery.core.security.AccessTokenRevocationService;
import com.project.delivery.core.security.JwtConfig;
import com.project.delivery.core.security.JwtTestConfigs;
import com.project.delivery.core.security.JwtTokenGenerator;
import com.project.delivery.core.security.JwtTokenParser;
import com.project.delivery.core.security.RefreshTokenClaims;
import com.project.delivery.core.service.RedisService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.security.Key;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshSessionServiceImplTest {
    private static final long ACCOUNT_ID = 42L;
    private static final String PREFIX = "customer:session:42:";
    private static final String INDEX = "customer:sessions:42";
    private static final Duration IDLE = Duration.ofDays(7);

    @Mock private RedisService redis;
    @Mock private RefreshSessionRedisStore store;
    @Mock private AccessTokenRevocationService revocation;
    private final UUID sid = UUID.randomUUID();
    private final UUID jti = UUID.randomUUID();
    private final String key = PREFIX + sid;
    private final AccountTokenData account = new AccountTokenData(ACCOUNT_ID, Set.of());

    private JwtConfig config;
    private JwtTokenGenerator generator;
    private JwtTokenParser parser;
    private RefreshSessionServiceImpl service;

    @BeforeEach
    void setUp() {
        config = JwtTestConfigs.jwtConfig();

        Key signingKey = config.jwtSigningKey();
        generator = new JwtTokenGenerator(config, signingKey);
        parser = new JwtTokenParser(config, signingKey);
        service = serviceWith(RefreshSessionPolicy.defaults());
    }

    @Test
    void createSession_storesNewSessionUnderItsSidWithCustomerLimit() {
        var response = service.createSession(AccountType.CUSTOMER, account);

        var stored = ArgumentCaptor.forClass(RefreshTokenSession.class);
        verify(store).create(eq(INDEX), eq(PREFIX), stored.capture(), eq(IDLE), eq(3));
        RefreshTokenClaims claims = parser.parseRefreshToken(response.refreshToken());
        assertEquals(claims.sid(), stored.getValue().sid());
        assertEquals(claims.jti(), stored.getValue().jti());
        assertEquals(stored.getValue().issuedAt(), stored.getValue().authenticatedAt());
    }

    @Test
    void createSession_revokesAccessTokensOfEvictedSessions() {
        UUID evicted = UUID.randomUUID();
        when(store.create(eq(INDEX), eq(PREFIX), any(), eq(IDLE), eq(3))).thenReturn(List.of(evicted));

        service.createSession(AccountType.CUSTOMER, account);

        verify(revocation).revokeSessions(AccountType.CUSTOMER, List.of(evicted));
    }

    @Test
    void createSession_usesLimitOfAccountType() {
        service.createSession(AccountType.SHIPPER, account);

        verify(store).create(eq("shipper:sessions:42"), eq("shipper:session:42:"), any(), eq(IDLE), eq(1));
    }

    @Test
    void createSession_eachLoginGetsNewSid() {
        var first = parser.parseRefreshToken(service.createSession(AccountType.CUSTOMER, account).refreshToken());
        var second = parser.parseRefreshToken(service.createSession(AccountType.CUSTOMER, account).refreshToken());

        assertNotEquals(first.sid(), second.sid());
    }

    @Test
    void rotation_keepsSidAndAuthenticatedAtAndStoresNewJti() {
        Instant authenticatedAt = Instant.now().minus(Duration.ofDays(3));
        givenSession(new RefreshTokenSession(sid, jti, authenticatedAt, authenticatedAt));
        when(store.compareAndSet(eq(key), eq(INDEX), eq(jti), any(), eq(IDLE)))
                .thenReturn(RedisCompareAndSetResult.UPDATED);

        var response = service.rotateSession(AccountType.CUSTOMER, refreshToken(sid, jti), account);

        var stored = ArgumentCaptor.forClass(RefreshTokenSession.class);
        verify(store).compareAndSet(eq(key), eq(INDEX), eq(jti), stored.capture(), eq(IDLE));
        RefreshTokenClaims newClaims = parser.parseRefreshToken(response.refreshToken());
        assertEquals(sid, newClaims.sid());
        assertNotEquals(jti, newClaims.jti());
        assertEquals(newClaims.jti(), stored.getValue().jti());
        assertEquals(sid, stored.getValue().sid());
        assertEquals(authenticatedAt, stored.getValue().authenticatedAt());
        assertEquals(ACCOUNT_ID, parser.parseAccessToken(response.accessToken()).subjectId());
        assertEquals(sid, parser.parseAccessToken(response.accessToken()).sid());
        verifyNoInteractions(revocation);
    }

    @Test
    void rotation_withoutSession_isRejectedWithoutRevoking() {
        when(redis.get(key, RefreshTokenSession.class)).thenReturn(Optional.empty());

        assertRejected(refreshToken(sid, jti), ErrorCode.TOKEN_INVALID);

        verifyNoInteractions(store);
    }

    @Test
    void rotation_withReusedTokenOfSameLogin_revokesOnlyThatSession() {
        givenSession(currentSession(sid, UUID.randomUUID()));
        when(store.delete(key, INDEX, sid)).thenReturn(true);

        assertRejected(refreshToken(sid, jti), ErrorCode.TOKEN_INVALID);

        verify(store).delete(key, INDEX, sid);
        verify(revocation).revokeSession(AccountType.CUSTOMER, sid);
        verify(store, never()).compareAndSet(any(), any(), any(), any(), any());
        verify(store, never()).deleteAll(any(), any());
    }

    @Test
    void rotation_losingConcurrentCas_isRejected() {
        givenSession(currentSession(sid, jti));
        when(store.compareAndSet(eq(key), eq(INDEX), eq(jti), any(), eq(IDLE)))
                .thenReturn(RedisCompareAndSetResult.MISMATCH);

        assertRejected(refreshToken(sid, jti), ErrorCode.TOKEN_INVALID);
    }

    @Test
    void rotation_withForgedToken_neverTouchesRedis() {
        String forged = refreshToken(sid, jti) + "x";

        assertRejected(forged, ErrorCode.TOKEN_INVALID);

        verifyNoInteractions(redis, store, revocation);
    }

    @Test
    void rotation_pastAbsoluteTimeout_deletesSessionAndReportsExpired() {
        service = serviceWith(customerAbsoluteTimeout(Duration.ofDays(30)));
        Instant authenticatedAt = Instant.now().minus(Duration.ofDays(31));
        when(store.deleteIfJtiMatches(key, INDEX, sid, jti)).thenReturn(true);
        givenSession(new RefreshTokenSession(sid, jti, authenticatedAt, Instant.now()));

        assertRejected(refreshToken(sid, jti), ErrorCode.TOKEN_EXPIRED);

        verify(store).deleteIfJtiMatches(key, INDEX, sid, jti);
        verify(revocation).revokeSession(AccountType.CUSTOMER, sid);
        verify(store, never()).compareAndSet(any(), any(), any(), any(), any());
    }

    @Test
    void rotation_nearAbsoluteTimeout_capsTtlAtRemainingTime() {
        service = serviceWith(customerAbsoluteTimeout(Duration.ofDays(30)));
        Instant authenticatedAt = Instant.now().minus(Duration.ofDays(28));
        givenSession(new RefreshTokenSession(sid, jti, authenticatedAt, Instant.now()));
        when(store.compareAndSet(eq(key), eq(INDEX), eq(jti), any(), any()))
                .thenReturn(RedisCompareAndSetResult.UPDATED);

        service.rotateSession(AccountType.CUSTOMER, refreshToken(sid, jti), account);

        var ttl = ArgumentCaptor.forClass(Duration.class);
        verify(store).compareAndSet(eq(key), eq(INDEX), eq(jti), any(), ttl.capture());
        assertTrue(ttl.getValue().compareTo(Duration.ofDays(2)) <= 0);
        assertTrue(ttl.getValue().compareTo(Duration.ofDays(2).minusMinutes(1)) > 0);
    }

    @Test
    void absoluteTimeoutOfOtherAccountType_doesNotApply() {
        service = serviceWith(customerAbsoluteTimeout(Duration.ofDays(30)));
        Instant authenticatedAt = Instant.now().minus(Duration.ofDays(31));
        String shipperKey = "shipper:session:42:" + sid;
        when(redis.get(shipperKey, RefreshTokenSession.class))
                .thenReturn(Optional.of(new RefreshTokenSession(sid, jti, authenticatedAt, Instant.now())));
        when(store.compareAndSet(eq(shipperKey), eq("shipper:sessions:42"), eq(jti), any(), eq(IDLE)))
                .thenReturn(RedisCompareAndSetResult.UPDATED);

        String token = generator.generateRefreshToken(ACCOUNT_ID, AccountType.SHIPPER, sid, jti, Instant.now());

        assertNotNull(service.rotateSession(AccountType.SHIPPER, token, account));
    }

    @Test
    void logout_deletesSessionAndRevokesItsAccessTokens() {
        when(store.deleteIfJtiMatches(key, INDEX, sid, jti)).thenReturn(true);

        service.revokeSession(AccountType.CUSTOMER, refreshToken(sid, jti));

        verify(store).deleteIfJtiMatches(key, INDEX, sid, jti);
        verify(revocation).revokeSession(AccountType.CUSTOMER, sid);
        verifyNoInteractions(redis);
    }

    @Test
    void logout_withStaleTokenOfLiveSession_doesNotRevokeAccessTokens() {
        when(store.deleteIfJtiMatches(key, INDEX, sid, jti)).thenReturn(false);

        service.revokeSession(AccountType.CUSTOMER, refreshToken(sid, jti));

        verifyNoInteractions(revocation);
    }

    @Test
    void revokeAllSessions_deletesEverySessionOfAccount() {
        service.revokeAllSessions(AccountType.CUSTOMER, ACCOUNT_ID);

        verify(store).deleteAll(INDEX, PREFIX);
        verify(revocation).revokeIssuedBefore(eq(AccountType.CUSTOMER), eq(ACCOUNT_ID), any());
    }

    private void assertRejected(String token, String expectedCode) {
        BusinessException error = assertThrows(BusinessException.class,
                () -> service.rotateSession(AccountType.CUSTOMER, token, account));

        assertEquals(expectedCode, error.getCode());
    }

    private void givenSession(RefreshTokenSession session) {
        when(redis.get(key, RefreshTokenSession.class)).thenReturn(Optional.of(session));
    }

    private RefreshSessionServiceImpl serviceWith(RefreshSessionPolicy policy) {
        return new RefreshSessionServiceImpl(generator, parser, config, redis, store, policy, revocation);
    }

    private static RefreshSessionPolicy customerAbsoluteTimeout(Duration timeout) {
        return new RefreshSessionPolicy(timeout, Duration.ZERO, Duration.ZERO, 3, 1, 1);
    }

    private String refreshToken(UUID sessionId, UUID tokenId) {
        return generator.generateRefreshToken(ACCOUNT_ID, AccountType.CUSTOMER, sessionId, tokenId, Instant.now());
    }

    private static RefreshTokenSession currentSession(UUID sessionId, UUID tokenId) {
        Instant now = Instant.now();
        return new RefreshTokenSession(sessionId, tokenId, now, now);
    }
}
