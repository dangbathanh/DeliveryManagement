package com.project.delivery.auth.internal.service;

import com.project.delivery.auth.api.model.AccountTokenData;
import com.project.delivery.auth.internal.model.RefreshSessionRevokeResult;
import com.project.delivery.auth.internal.model.RefreshTokenSession;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.model.RedisCompareAndSetResult;
import com.project.delivery.core.security.JwtConfig;
import com.project.delivery.core.security.JwtTokenGenerator;
import com.project.delivery.core.security.JwtTokenParser;
import com.project.delivery.core.service.RedisService;
import com.project.delivery.core.util.Sha256TokenHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.security.Key;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshSessionServiceImplTest {
    private static final String KEY = "customer:session:42";
    private static final long ACCOUNT_ID = 42L;

    @Mock private RedisService redis;
    @Mock private RefreshSessionRedisStore store;
    private final UUID sessionId = UUID.randomUUID();
    private final UUID jti = UUID.randomUUID();
    private final Sha256TokenHasher hasher = new Sha256TokenHasher();
    private final AccountTokenData account = new AccountTokenData(ACCOUNT_ID, Set.of());

    private JwtTokenGenerator generator;
    private JwtTokenParser parser;
    private RefreshSessionServiceImpl service;

    @BeforeEach
    void setUp() {
        JwtConfig config = new JwtConfig();
        ReflectionTestUtils.setField(config, "secretKey", "unit-test-signing-key-0123456789abcdef");
        ReflectionTestUtils.setField(config, "accessTokenMinutes", 5L);
        ReflectionTestUtils.setField(config, "refreshTokenDays", 7L);

        Key signingKey = config.jwtSigningKey();
        generator = new JwtTokenGenerator(config, signingKey);
        parser = new JwtTokenParser(signingKey);
        service = new RefreshSessionServiceImpl(generator, parser, config, hasher, redis, store);
    }

    @Test
    void rotationReplacesJtiAndHashWithinTheSameSession() {
        String token = refreshToken(sessionId, jti);
        RefreshTokenSession current = storedSession(token, jti);
        when(redis.get(KEY, RefreshTokenSession.class)).thenReturn(Optional.of(current));
        when(redis.compareAndSet(eq(KEY), eq(current), any(RefreshTokenSession.class), eq(Duration.ofDays(7))))
                .thenReturn(RedisCompareAndSetResult.UPDATED);

        var response = service.rotateSession(AccountType.CUSTOMER, token, account);

        var updated = ArgumentCaptor.forClass(RefreshTokenSession.class);
        verify(redis).compareAndSet(eq(KEY), eq(current), updated.capture(), eq(Duration.ofDays(7)));
        var newClaims = parser.parseRefreshToken(response.refreshToken());
        assertEquals(sessionId, newClaims.sessionId());
        assertNotEquals(jti, newClaims.jti());
        assertEquals(newClaims.jti(), updated.getValue().jti());
        assertEquals(jti, updated.getValue().parentId());
        assertEquals(hasher.hash(response.refreshToken()), updated.getValue().refreshTokenHash());
        assertEquals(ACCOUNT_ID, parser.parseAccessToken(response.accessToken()).subjectId());
    }

    @Test
    void reuseRevokesTheMatchingSessionFamily() {
        String oldToken = refreshToken(sessionId, jti);
        UUID currentJti = UUID.randomUUID();
        RefreshTokenSession current = storedSession(refreshToken(sessionId, currentJti), currentJti);
        when(redis.get(KEY, RefreshTokenSession.class)).thenReturn(Optional.of(current));
        when(store.revokeSessionFamily(KEY, sessionId)).thenReturn(RefreshSessionRevokeResult.DELETED);

        BusinessException error = assertThrows(BusinessException.class,
                () -> service.rotateSession(AccountType.CUSTOMER, oldToken, account));

        assertEquals(ErrorCode.REFRESH_TOKEN_REUSED, error.getCode());
        verify(store).revokeSessionFamily(KEY, sessionId);
    }

    @Test
    void logoutFromAnOldLoginLeavesCurrentSessionAlone() {
        String oldToken = refreshToken(UUID.randomUUID(), UUID.randomUUID());
        RefreshTokenSession current = storedSession(refreshToken(sessionId, jti), jti);
        when(redis.get(KEY, RefreshTokenSession.class)).thenReturn(Optional.of(current));

        service.revokeSession(AccountType.CUSTOMER, oldToken);

        verifyNoInteractions(store);
        verifyNoMoreInteractions(redis);
    }

    private String refreshToken(UUID family, UUID tokenId) {
        return generator.generateRefreshToken(ACCOUNT_ID, AccountType.CUSTOMER, family, tokenId, Instant.now());
    }

    private RefreshTokenSession storedSession(String token, UUID tokenId) {
        return new RefreshTokenSession(sessionId, ACCOUNT_ID, hasher.hash(token), tokenId, null, Instant.now());
    }
}
