package com.project.delivery.auth.internal.service;

import com.project.delivery.auth.api.dto.response.AuthTokenResponse;
import com.project.delivery.auth.api.model.AccountTokenData;
import com.project.delivery.auth.api.model.RefreshTokenAccountData;
import com.project.delivery.auth.api.service.RefreshSessionService;
import com.project.delivery.auth.internal.model.RefreshSessionRevokeResult;
import com.project.delivery.auth.internal.model.RefreshTokenSession;
import com.project.delivery.auth.internal.util.RefreshSessionRedisKeyFactory;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.model.RedisCompareAndSetResult;
import com.project.delivery.core.security.JwtConfig;
import com.project.delivery.core.security.JwtTokenGenerator;
import com.project.delivery.core.security.JwtTokenParser;
import com.project.delivery.core.security.RefreshTokenClaims;
import com.project.delivery.core.service.RedisService;
import com.project.delivery.core.util.Sha256TokenHasher;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshSessionServiceImpl implements RefreshSessionService {

    private final JwtTokenGenerator jwtTokenGenerator;
    private final JwtTokenParser jwtTokenParser;
    private final JwtConfig jwtConfig;
    private final Sha256TokenHasher tokenHasher;
    private final RedisService redisService;
    private final RefreshSessionRedisStore refreshSessionRedisStore;

    @Override
    public AuthTokenResponse createSession(
            AccountType accountType,
            AccountTokenData accountTokenData
    ) {
        Instant now = Instant.now();
        UUID sessionId = UUID.randomUUID();
        UUID refreshTokenId = UUID.randomUUID();
        Set<String> roles = Set.copyOf(accountTokenData.roles());

        String accessToken = jwtTokenGenerator.generateAccessToken(
                accountTokenData.accountId(),
                accountType,
                roles,
                now
        );

        String refreshToken = jwtTokenGenerator.generateRefreshToken(
                accountTokenData.accountId(),
                accountType,
                sessionId,
                refreshTokenId,
                now
        );

        RefreshTokenSession session = new RefreshTokenSession(
                sessionId,
                accountTokenData.accountId(),
                tokenHasher.hash(refreshToken),
                refreshTokenId,
                null,
                now
        );

        String sessionKey = RefreshSessionRedisKeyFactory.session(
                accountType,
                accountTokenData.accountId()
        );

        redisService.set(
                sessionKey,
                session,
                refreshTokenTtl()
        );

        log.info(
                "Refresh session created. accountType={}, accountId={}, sessionId={}",
                accountType,
                accountTokenData.accountId(),
                sessionId
        );

        return new AuthTokenResponse(
                accessToken,
                refreshToken
        );
    }

    @Override
    public RefreshTokenAccountData getAccountFromRefreshToken(
            AccountType expectedAccountType,
            String refreshToken
    ) {
        RefreshTokenClaims refreshTokenClaims = parseAndValidateRefreshToken(
                expectedAccountType,
                refreshToken
        );

        return new RefreshTokenAccountData(
                refreshTokenClaims.accountType(),
                refreshTokenClaims.subjectId()
        );
    }

    @Override
    public AuthTokenResponse rotateSession(
            AccountType expectedAccountType,
            String refreshToken,
            AccountTokenData accountTokenData
    ) {
        RefreshTokenClaims refreshTokenClaims = parseAndValidateRefreshToken(
                expectedAccountType,
                refreshToken
        );

        if (!refreshTokenClaims.subjectId().equals(accountTokenData.accountId())) {
            throw tokenInvalid();
        }

        String sessionKey = RefreshSessionRedisKeyFactory.session(
                refreshTokenClaims.accountType(),
                refreshTokenClaims.subjectId()
        );

        RefreshTokenSession currentSession = redisService.get(
                        sessionKey,
                        RefreshTokenSession.class
                )
                .orElseThrow(this::tokenInvalid);

        validateCurrentSession(refreshTokenClaims, currentSession);

        String suppliedTokenHash = tokenHasher.hash(refreshToken);

        if (isTokenMismatch(
                refreshTokenClaims,
                currentSession,
                suppliedTokenHash
        )) {
            revokeReusedSession(
                    sessionKey,
                    refreshTokenClaims.accountType(),
                    currentSession
            );
        }

        Instant now = Instant.now();
        UUID newRefreshTokenId = UUID.randomUUID();
        Set<String> roles = Set.copyOf(accountTokenData.roles());

        String newAccessToken = jwtTokenGenerator.generateAccessToken(
                accountTokenData.accountId(),
                refreshTokenClaims.accountType(),
                roles,
                now
        );

        String newRefreshToken = jwtTokenGenerator.generateRefreshToken(
                accountTokenData.accountId(),
                refreshTokenClaims.accountType(),
                refreshTokenClaims.sessionId(),
                newRefreshTokenId,
                now
        );

        RefreshTokenSession rotatedSession = new RefreshTokenSession(
                refreshTokenClaims.sessionId(),
                accountTokenData.accountId(),
                tokenHasher.hash(newRefreshToken),
                newRefreshTokenId,
                currentSession.jti(),
                now
        );

        RedisCompareAndSetResult result = redisService.compareAndSet(
                sessionKey,
                currentSession,
                rotatedSession,
                refreshTokenTtl()
        );

        handleRotationResult(
                result,
                sessionKey,
                refreshTokenClaims
        );

        log.info(
                "Refresh token rotated. accountType={}, accountId={}, sessionId={}",
                refreshTokenClaims.accountType(),
                accountTokenData.accountId(),
                refreshTokenClaims.sessionId()
        );

        return new AuthTokenResponse(
                newAccessToken,
                newRefreshToken
        );
    }

    @Override
    public void revokeSession(
            AccountType expectedAccountType,
            String refreshToken
    ) {
        RefreshTokenClaims refreshTokenClaims = parseAndValidateRefreshToken(
                expectedAccountType,
                refreshToken
        );

        String sessionKey = RefreshSessionRedisKeyFactory.session(
                refreshTokenClaims.accountType(),
                refreshTokenClaims.subjectId()
        );

        RefreshTokenSession currentSession = redisService.get(
                        sessionKey,
                        RefreshTokenSession.class
                )
                .orElse(null);

        if (currentSession == null) {
            return;
        }

        if (!refreshTokenClaims.subjectId().equals(currentSession.accountId())) {
            throw tokenInvalid();
        }

        if (!refreshTokenClaims.sessionId().equals(currentSession.sessionId())) {
            return;
        }

        String suppliedTokenHash = tokenHasher.hash(refreshToken);

        if (isTokenMismatch(
                refreshTokenClaims,
                currentSession,
                suppliedTokenHash
        )) {
            revokeReusedSession(
                    sessionKey,
                    refreshTokenClaims.accountType(),
                    currentSession
            );
        }

        RefreshSessionRevokeResult result = refreshSessionRedisStore.revokeSessionFamily(
                sessionKey,
                refreshTokenClaims.sessionId()
        );

        if (result != RefreshSessionRevokeResult.DELETED) {
            return;
        }

        log.info(
                "Refresh session revoked. accountType={}, accountId={}, sessionId={}",
                refreshTokenClaims.accountType(),
                refreshTokenClaims.subjectId(),
                refreshTokenClaims.sessionId()
        );
    }

    @Override
    public void revokeAllSessions(
            AccountType accountType,
            Long accountId
    ) {
        String sessionKey = RefreshSessionRedisKeyFactory.session(
                accountType,
                accountId
        );

        boolean deleted = redisService.delete(sessionKey);

        log.info(
                "Refresh session revoked by account. accountType={}, accountId={}, sessionExisted={}",
                accountType,
                accountId,
                deleted
        );
    }

    private RefreshTokenClaims parseRefreshToken(String refreshToken) {
        try {
            return jwtTokenParser.parseRefreshToken(refreshToken);
        } catch (ExpiredJwtException exception) {
            throw new BusinessException(
                    HttpStatus.UNAUTHORIZED,
                    ErrorCode.TOKEN_EXPIRED
            );
        } catch (JwtException | IllegalArgumentException exception) {
            throw tokenInvalid();
        }
    }

    private RefreshTokenClaims parseAndValidateRefreshToken(
            AccountType expectedAccountType,
            String refreshToken
    ) {
        RefreshTokenClaims refreshTokenClaims = parseRefreshToken(refreshToken);

        if (refreshTokenClaims.accountType() != expectedAccountType) {
            throw tokenInvalid();
        }

        return refreshTokenClaims;
    }

    private void validateCurrentSession(
            RefreshTokenClaims refreshTokenClaims,
            RefreshTokenSession session
    ) {
        if (!refreshTokenClaims.subjectId().equals(session.accountId())
                || !refreshTokenClaims.sessionId().equals(session.sessionId())) {
            throw tokenInvalid();
        }
    }

    private boolean isTokenMismatch(
            RefreshTokenClaims refreshTokenClaims,
            RefreshTokenSession session,
            String suppliedTokenHash
    ) {
        return !refreshTokenClaims.jti().equals(session.jti())
                || !suppliedTokenHash.equals(session.refreshTokenHash());
    }

    private void handleRotationResult(
            RedisCompareAndSetResult result,
            String sessionKey,
            RefreshTokenClaims refreshTokenClaims
    ) {
        if (result == RedisCompareAndSetResult.UPDATED) {
            return;
        }

        if (result == RedisCompareAndSetResult.NOT_FOUND) {
            throw tokenInvalid();
        }

        RefreshTokenSession latestSession = redisService.get(
                        sessionKey,
                        RefreshTokenSession.class
                )
                .orElseThrow(this::tokenInvalid);

        if (!refreshTokenClaims.sessionId().equals(latestSession.sessionId())) {
            throw tokenInvalid();
        }

        revokeReusedSession(
                sessionKey,
                refreshTokenClaims.accountType(),
                latestSession
        );
    }

    private void revokeReusedSession(
            String sessionKey,
            AccountType accountType,
            RefreshTokenSession expectedSession
    ) {
        RefreshSessionRevokeResult result = refreshSessionRedisStore.revokeSessionFamily(
                sessionKey,
                expectedSession.sessionId()
        );

        if (result == RefreshSessionRevokeResult.DIFFERENT_SESSION) {
            throw tokenInvalid();
        }

        log.warn(
                "Refresh token reuse detected. accountType={}, accountId={}, sessionId={}, revokeResult={}",
                accountType,
                expectedSession.accountId(),
                expectedSession.sessionId(),
                result
        );

        throw new BusinessException(
                HttpStatus.UNAUTHORIZED,
                ErrorCode.REFRESH_TOKEN_REUSED
        );
    }

    private Duration refreshTokenTtl() {
        return Duration.ofDays(jwtConfig.getRefreshTokenDays());
    }

    private BusinessException tokenInvalid() {
        return new BusinessException(
                HttpStatus.UNAUTHORIZED,
                ErrorCode.TOKEN_INVALID
        );
    }
}
