package com.project.delivery.auth.internal.service;

import com.project.delivery.auth.api.dto.response.AuthTokenResponse;
import com.project.delivery.auth.api.model.AccountTokenData;
import com.project.delivery.auth.api.model.RefreshTokenAccountData;
import com.project.delivery.auth.api.service.RefreshSessionService;
import com.project.delivery.auth.internal.config.RefreshSessionPolicy;
import com.project.delivery.auth.internal.model.RefreshTokenSession;
import com.project.delivery.auth.internal.util.RefreshSessionRedisKeyFactory;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.model.RedisCompareAndSetResult;
import com.project.delivery.core.security.AccessTokenRevocationService;
import com.project.delivery.core.security.JwtConfig;
import com.project.delivery.core.security.JwtTokenGenerator;
import com.project.delivery.core.security.JwtTokenParser;
import com.project.delivery.core.security.RefreshTokenClaims;
import com.project.delivery.core.service.RedisService;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshSessionServiceImpl implements RefreshSessionService {

    private final JwtTokenGenerator jwtTokenGenerator;
    private final JwtTokenParser jwtTokenParser;
    private final JwtConfig jwtConfig;
    private final RedisService redisService;
    private final RefreshSessionRedisStore refreshSessionRedisStore;
    private final RefreshSessionPolicy refreshSessionPolicy;
    private final AccessTokenRevocationService accessTokenRevocationService;

    @Override
    public AuthTokenResponse createSession(
            AccountType accountType,
            AccountTokenData accountTokenData
    ) {
        Long accountId = accountTokenData.accountId();
        Instant now = Instant.now();
        UUID sid = UUID.randomUUID();

        IssuedTokens tokens = issueTokens(
                accountId,
                accountType,
                accountTokenData.roles(),
                sid,
                now,
                now
        );

        List<UUID> evicted = refreshSessionRedisStore.create(
                RefreshSessionRedisKeyFactory.sessionIndex(accountType, accountId),
                RefreshSessionRedisKeyFactory.sessionPrefix(accountType, accountId),
                tokens.session(),
                sessionTtl(accountType, now, now),
                refreshSessionPolicy.maxSessions(accountType)
        );

        accessTokenRevocationService.revokeSessions(accountType, evicted);

        log.info(
                "Refresh session created. accountType={}, accountId={}, evictedSessions={}",
                accountType,
                accountId,
                evicted.size()
        );

        return tokens.response();
    }

    @Override
    public RefreshTokenAccountData getAccountFromRefreshToken(
            AccountType expectedAccountType,
            String refreshToken
    ) {
        RefreshTokenClaims claims = parseRefreshToken(expectedAccountType, refreshToken);

        return new RefreshTokenAccountData(
                claims.accountType(),
                claims.subjectId()
        );
    }

    @Override
    public AuthTokenResponse rotateSession(
            AccountType expectedAccountType,
            String refreshToken,
            AccountTokenData accountTokenData
    ) {
        RefreshTokenClaims claims = parseRefreshToken(expectedAccountType, refreshToken);
        String sessionKey = sessionKey(claims);
        String indexKey = indexKey(claims);

        RefreshTokenSession current = requireCurrentToken(sessionKey, indexKey, claims);

        Instant now = Instant.now();
        Duration ttl = sessionTtl(claims.accountType(), current.authenticatedAt(), now);

        if (!ttl.isPositive()) {
            if (refreshSessionRedisStore.deleteIfJtiMatches(sessionKey, indexKey, claims.sid(), claims.jti())) {
                accessTokenRevocationService.revokeSession(claims.accountType(), claims.sid());
            }

            log.info(
                    "Refresh session reached absolute timeout. accountType={}, accountId={}",
                    claims.accountType(),
                    claims.subjectId()
            );

            throw new BusinessException(
                    HttpStatus.UNAUTHORIZED,
                    ErrorCode.TOKEN_EXPIRED
            );
        }

        IssuedTokens tokens = issueTokens(
                claims.subjectId(),
                claims.accountType(),
                accountTokenData.roles(),
                claims.sid(),
                current.authenticatedAt(),
                now
        );

        RedisCompareAndSetResult result = refreshSessionRedisStore.compareAndSet(
                sessionKey,
                indexKey,
                claims.jti(),
                tokens.session(),
                ttl
        );

        if (result != RedisCompareAndSetResult.UPDATED) {
            throw tokenInvalid();
        }

        log.info(
                "Refresh token rotated. accountType={}, accountId={}",
                claims.accountType(),
                claims.subjectId()
        );

        return tokens.response();
    }

    @Override
    public void revokeSession(
            AccountType expectedAccountType,
            String refreshToken
    ) {
        RefreshTokenClaims claims = parseRefreshToken(expectedAccountType, refreshToken);

        boolean deleted = refreshSessionRedisStore.deleteIfJtiMatches(
                sessionKey(claims),
                indexKey(claims),
                claims.sid(),
                claims.jti()
        );

        if (deleted) {
            accessTokenRevocationService.revokeSession(claims.accountType(), claims.sid());
        }

        log.info(
                "Refresh session logout. accountType={}, accountId={}, deleted={}",
                claims.accountType(),
                claims.subjectId(),
                deleted
        );
    }

    @Override
    public void revokeAllSessions(
            AccountType accountType,
            Long accountId
    ) {
        int deleted = refreshSessionRedisStore.deleteAll(
                RefreshSessionRedisKeyFactory.sessionIndex(accountType, accountId),
                RefreshSessionRedisKeyFactory.sessionPrefix(accountType, accountId)
        );

        accessTokenRevocationService.revokeIssuedBefore(accountType, accountId, Instant.now());

        log.info(
                "Refresh sessions revoked by account. accountType={}, accountId={}, deletedSessions={}",
                accountType,
                accountId,
                deleted
        );
    }

    private RefreshTokenSession requireCurrentToken(
            String sessionKey,
            String indexKey,
            RefreshTokenClaims claims
    ) {
        RefreshTokenSession session = redisService.get(sessionKey, RefreshTokenSession.class)
                .orElseThrow(this::tokenInvalid);

        if (!claims.jti().equals(session.jti())) {
            boolean revoked = refreshSessionRedisStore.delete(sessionKey, indexKey, claims.sid());
            accessTokenRevocationService.revokeSession(claims.accountType(), claims.sid());

            log.warn(
                    "Refresh token reuse detected. accountType={}, accountId={}, sessionRevoked={}",
                    claims.accountType(),
                    claims.subjectId(),
                    revoked
            );

            throw tokenInvalid();
        }

        return session;
    }

    private IssuedTokens issueTokens(
            Long accountId,
            AccountType accountType,
            Set<String> roles,
            UUID sid,
            Instant authenticatedAt,
            Instant now
    ) {
        UUID refreshTokenId = UUID.randomUUID();

        String accessToken = jwtTokenGenerator.generateAccessToken(
                accountId,
                accountType,
                Set.copyOf(roles),
                sid,
                now
        );

        String refreshToken = jwtTokenGenerator.generateRefreshToken(
                accountId,
                accountType,
                sid,
                refreshTokenId,
                now
        );

        return new IssuedTokens(
                new AuthTokenResponse(accessToken, refreshToken),
                new RefreshTokenSession(sid, refreshTokenId, authenticatedAt, now)
        );
    }

    private RefreshTokenClaims parseRefreshToken(
            AccountType expectedAccountType,
            String refreshToken
    ) {
        RefreshTokenClaims claims;

        try {
            claims = jwtTokenParser.parseRefreshToken(refreshToken);
        } catch (ExpiredJwtException exception) {
            throw new BusinessException(
                    HttpStatus.UNAUTHORIZED,
                    ErrorCode.TOKEN_EXPIRED
            );
        } catch (JwtException | IllegalArgumentException exception) {
            throw tokenInvalid();
        }

        if (claims.accountType() != expectedAccountType) {
            throw tokenInvalid();
        }

        return claims;
    }

    private String sessionKey(RefreshTokenClaims claims) {
        return RefreshSessionRedisKeyFactory.session(
                claims.accountType(),
                claims.subjectId(),
                claims.sid()
        );
    }

    private String indexKey(RefreshTokenClaims claims) {
        return RefreshSessionRedisKeyFactory.sessionIndex(
                claims.accountType(),
                claims.subjectId()
        );
    }

    private Duration sessionTtl(
            AccountType accountType,
            Instant authenticatedAt,
            Instant now
    ) {
        Duration idleTimeout = Duration.ofDays(jwtConfig.getRefreshTokenDays());
        Duration absoluteTimeout = refreshSessionPolicy.absoluteTimeout(accountType);

        if (absoluteTimeout.isZero()) {
            return idleTimeout;
        }

        Duration remaining = Duration.between(now, authenticatedAt.plus(absoluteTimeout));

        return remaining.compareTo(idleTimeout) < 0 ? remaining : idleTimeout;
    }

    private BusinessException tokenInvalid() {
        return new BusinessException(
                HttpStatus.UNAUTHORIZED,
                ErrorCode.TOKEN_INVALID
        );
    }

    private record IssuedTokens(
            AuthTokenResponse response,
            RefreshTokenSession session
    ) {
    }
}
