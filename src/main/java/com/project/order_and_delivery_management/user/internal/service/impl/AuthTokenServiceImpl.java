package com.project.order_and_delivery_management.user.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.AccountStatus;
import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.core.model.RedisCompareAndDeleteResult;
import com.project.order_and_delivery_management.core.model.RedisCompareAndSetResult;
import com.project.order_and_delivery_management.core.security.JwtConfig;
import com.project.order_and_delivery_management.core.security.JwtTokenGenerator;
import com.project.order_and_delivery_management.core.security.JwtTokenParser;
import com.project.order_and_delivery_management.core.security.RefreshTokenClaims;
import com.project.order_and_delivery_management.core.service.RedisService;
import com.project.order_and_delivery_management.core.util.AuthRedisKeyFactory;
import com.project.order_and_delivery_management.core.util.Sha256TokenHasher;
import com.project.order_and_delivery_management.user.api.dto.response.AuthTokenResponse;
import com.project.order_and_delivery_management.user.api.service.AuthTokenService;
import com.project.order_and_delivery_management.user.internal.entity.AdminAccount;
import com.project.order_and_delivery_management.user.internal.entity.AdminRole;
import com.project.order_and_delivery_management.user.internal.entity.Customer;
import com.project.order_and_delivery_management.user.internal.entity.Shipper;
import com.project.order_and_delivery_management.user.internal.model.AccountTokenData;
import com.project.order_and_delivery_management.user.internal.model.RefreshTokenSession;
import com.project.order_and_delivery_management.user.internal.repository.AdminAccountRepository;
import com.project.order_and_delivery_management.user.internal.repository.CustomerRepository;
import com.project.order_and_delivery_management.user.internal.repository.ShipperRepository;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthTokenServiceImpl implements AuthTokenService {

    private final JwtTokenGenerator jwtTokenGenerator;
    private final JwtTokenParser jwtTokenParser;
    private final JwtConfig jwtConfig;
    private final Sha256TokenHasher tokenHasher;
    private final RedisService redisService;

    private final CustomerRepository customerRepository;
    private final ShipperRepository shipperRepository;
    private final AdminAccountRepository adminAccountRepository;

    @Override
    public AuthTokenResponse createSession(
            AuthDomain domain,
            Long accountId,
            Set<String> roles,
            String accountStatus
    ) {
        Instant now = Instant.now();
        UUID sessionId = UUID.randomUUID();
        UUID refreshJti = UUID.randomUUID();

        Set<String> safeRoles = roles == null
                ? Set.of()
                : Set.copyOf(roles);

        String accessToken =
                jwtTokenGenerator.generateAccessToken(
                        accountId,
                        domain,
                        safeRoles,
                        now
                );

        String refreshToken =
                jwtTokenGenerator.generateRefreshToken(
                        accountId,
                        domain,
                        sessionId,
                        refreshJti,
                        now
                );

        RefreshTokenSession session =
                new RefreshTokenSession(
                        sessionId,
                        accountId,
                        tokenHasher.hash(refreshToken),
                        refreshJti,
                        null,
                        now
                );

        String sessionKey =
                AuthRedisKeyFactory.session(
                        domain,
                        accountId
                );

        /*
         * Mỗi tài khoản chỉ có một session.
         * SET sẽ ghi đè session cũ khi đăng nhập lại.
         */
        redisService.set(
                sessionKey,
                session,
                refreshTokenTtl()
        );

        log.info(
                "Authentication session created. domain={}, accountId={}, sessionId={}",
                domain,
                accountId,
                sessionId
        );

        return new AuthTokenResponse(
                accessToken,
                refreshToken,
                domain.name(),
                accountStatus
        );
    }

    @Override
    @Transactional
    public AuthTokenResponse rotate(
            AuthDomain expectedDomain,
            String refreshToken
    ) {
        RefreshTokenClaims claims =
                parseRefreshToken(refreshToken);

        validateDomain(expectedDomain, claims.domain());

        AccountTokenData account = loadAccountTokenData(
                claims.domain(),
                claims.subjectId()
        );

        String sessionKey =
                AuthRedisKeyFactory.session(
                        claims.domain(),
                        claims.subjectId()
                );

        RefreshTokenSession currentSession =
                redisService.get(
                                sessionKey,
                                RefreshTokenSession.class
                        )
                        .orElseThrow(this::tokenInvalid);

        /*
         * Khác sessionId nghĩa là refresh token thuộc lần
         * đăng nhập cũ. Không được xóa session mới.
         */
        validateCurrentSession(claims, currentSession);

        String suppliedTokenHash =
                tokenHasher.hash(refreshToken);

        if (isTokenMismatch(
                claims,
                currentSession,
                suppliedTokenHash
        )) {
            revokeReusedSession(
                    sessionKey,
                    claims.domain(),
                    currentSession
            );
        }

        Instant now = Instant.now();
        UUID newRefreshJti = UUID.randomUUID();

        String newAccessToken =
                jwtTokenGenerator.generateAccessToken(
                        account.accountId(),
                        claims.domain(),
                        account.roles(),
                        now
                );

        String newRefreshToken =
                jwtTokenGenerator.generateRefreshToken(
                        account.accountId(),
                        claims.domain(),
                        claims.sessionId(),
                        newRefreshJti,
                        now
                );

        RefreshTokenSession rotatedSession =
                new RefreshTokenSession(
                        claims.sessionId(),
                        account.accountId(),
                        tokenHasher.hash(newRefreshToken),
                        newRefreshJti,
                        currentSession.jti(),
                        now
                );

        RedisCompareAndSetResult result =
                redisService.compareAndSet(
                        sessionKey,
                        currentSession,
                        rotatedSession,
                        refreshTokenTtl()
                );

        handleRotationResult(
                result,
                sessionKey,
                claims
        );

        log.info(
                "Refresh token rotated. domain={}, accountId={}, sessionId={}",
                claims.domain(),
                account.accountId(),
                claims.sessionId()
        );

        return new AuthTokenResponse(
                newAccessToken,
                newRefreshToken,
                claims.domain().name(),
                account.accountStatus()
        );
    }

    @Override
    public void revoke(AuthDomain expectedDomain, String refreshToken) {
        RefreshTokenClaims claims = parseRefreshToken(refreshToken);

        if (claims.domain() != expectedDomain) {
            throw tokenInvalid();
        }

        String sessionKey = AuthRedisKeyFactory.session(claims.domain(), claims.subjectId());

        RefreshTokenSession currentSession = redisService
                .get(sessionKey, RefreshTokenSession.class)
                .orElse(null);

        if (currentSession == null) {
            return;
        }

        validateCurrentSession(claims, currentSession);

        String suppliedTokenHash = tokenHasher.hash(refreshToken);

        if (isTokenMismatch(claims, currentSession, suppliedTokenHash)) {
            revokeReusedSession(sessionKey, claims.domain(), currentSession);
        }

        RedisCompareAndDeleteResult result =
                redisService.compareAndDelete(sessionKey, currentSession);

        if (result == RedisCompareAndDeleteResult.NOT_FOUND) {
            return;
        }

        if (result == RedisCompareAndDeleteResult.MISMATCH) {
            throw tokenInvalid();
        }

        log.info(
                "Authentication session revoked. domain={}, accountId={}, sessionId={}",
                claims.domain(),
                claims.subjectId(),
                claims.sessionId()
        );
    }

    @Override
    public void revokeAll(
            AuthDomain domain,
            Long accountId
    ) {
        String sessionKey =
                AuthRedisKeyFactory.session(
                        domain,
                        accountId
                );

        boolean deleted =
                redisService.delete(sessionKey);

        log.info(
                "Authentication session revoked by account. domain={}, accountId={}, sessionExisted={}",
                domain,
                accountId,
                deleted
        );
    }

    private RefreshTokenClaims parseRefreshToken(
            String refreshToken
    ) {
        try {
            return jwtTokenParser.parseRefreshToken(
                    refreshToken
            );
        } catch (ExpiredJwtException exception) {
            throw new BusinessException(
                    HttpStatus.UNAUTHORIZED,
                    ErrorCode.TOKEN_EXPIRED
            );
        } catch (JwtException | IllegalArgumentException exception) {
            throw tokenInvalid();
        }
    }

    private void validateDomain(
            AuthDomain expectedDomain,
            AuthDomain actualDomain
    ) {
        if (actualDomain != expectedDomain) {
            throw tokenInvalid();
        }
    }

    private void validateCurrentSession(
            RefreshTokenClaims claims,
            RefreshTokenSession session
    ) {
        if (!claims.subjectId().equals(session.accountId())
                || !claims.sessionId().equals(session.sessionId())) {
            throw tokenInvalid();
        }
    }

    private boolean isTokenMismatch(
            RefreshTokenClaims claims,
            RefreshTokenSession session,
            String suppliedTokenHash
    ) {
        return !claims.jti().equals(session.jti())
                || !suppliedTokenHash.equals(
                session.refreshTokenHash()
        );
    }

    private void handleRotationResult(
            RedisCompareAndSetResult result,
            String sessionKey,
            RefreshTokenClaims claims
    ) {
        if (result == RedisCompareAndSetResult.UPDATED) {
            return;
        }

        if (result == RedisCompareAndSetResult.NOT_FOUND) {
            throw tokenInvalid();
        }

        /*
         * CAS mismatch có thể do:
         *
         * 1. Hai request cùng refresh một token.
         * 2. Token cũ bị reuse.
         * 3. Tài khoản vừa đăng nhập lại và tạo session mới.
         *
         * Phải đọc lại session để không xóa nhầm session
         * của lần đăng nhập mới.
         */
        RefreshTokenSession latestSession =
                redisService.get(
                                sessionKey,
                                RefreshTokenSession.class
                        )
                        .orElseThrow(this::tokenInvalid);

        if (!claims.sessionId().equals(
                latestSession.sessionId()
        )) {
            throw tokenInvalid();
        }

        revokeReusedSession(
                sessionKey,
                claims.domain(),
                latestSession
        );
    }

    private void revokeReusedSession(
            String sessionKey,
            AuthDomain domain,
            RefreshTokenSession expectedSession
    ) {
        RedisCompareAndDeleteResult result =
                redisService.compareAndDelete(
                        sessionKey,
                        expectedSession
                );

        /*
         * Nếu session vừa được rotation trong cùng session family,
         * đọc value mới và thử thu hồi value đó một lần.
         */
        if (result == RedisCompareAndDeleteResult.MISMATCH) {
            redisService.get(
                            sessionKey,
                            RefreshTokenSession.class
                    )
                    .filter(latestSession ->
                            expectedSession.sessionId().equals(
                                    latestSession.sessionId()
                            )
                    )
                    .ifPresent(latestSession ->
                            redisService.compareAndDelete(
                                    sessionKey,
                                    latestSession
                            )
                    );
        }

        log.warn(
                "Refresh token reuse detected. domain={}, accountId={}, sessionId={}",
                domain,
                expectedSession.accountId(),
                expectedSession.sessionId()
        );

        throw new BusinessException(
                HttpStatus.UNAUTHORIZED,
                ErrorCode.REFRESH_TOKEN_REUSED
        );
    }

    private Duration refreshTokenTtl() {
        return Duration.ofDays(
                jwtConfig.getRefreshTokenDays()
        );
    }

    private BusinessException tokenInvalid() {
        return new BusinessException(
                HttpStatus.UNAUTHORIZED,
                ErrorCode.TOKEN_INVALID
        );
    }

    private AccountTokenData loadAccountTokenData(
            AuthDomain domain,
            Long accountId
    ) {
        return switch (domain) {
            case CUSTOMER -> loadCustomer(accountId);
            case SHIPPER -> loadShipper(accountId);
            case ADMIN -> loadAdmin(accountId);
        };
    }

    private AccountTokenData loadCustomer(Long accountId) {
        Customer customer = customerRepository.findById(accountId)
                .orElseThrow(() -> {
                    revokeAll(AuthDomain.CUSTOMER, accountId);
                    return tokenInvalid();
                });

        customer.restoreExpiredSuspension(Instant.now());

        AccountStatus status = customer.getAccountStatus();

        rejectRestrictedRefresh(AuthDomain.CUSTOMER, customer.getId(), status);

        if (status != AccountStatus.ACTIVE) {
            revokeAll(AuthDomain.CUSTOMER, customer.getId());
            throw new BusinessException(HttpStatus.FORBIDDEN, ErrorCode.ACCOUNT_INACTIVE);
        }

        return new AccountTokenData(
                customer.getId(),
                Set.of(),
                status.name()
        );
    }

    private AccountTokenData loadShipper(Long accountId) {
        Shipper shipper = shipperRepository.findById(accountId)
                .orElseThrow(() -> {
                    revokeAll(AuthDomain.SHIPPER, accountId);
                    return tokenInvalid();
                });

        shipper.restoreExpiredSuspension(Instant.now());

        AccountStatus status = shipper.getAccountStatus();

        rejectRestrictedRefresh(AuthDomain.SHIPPER, shipper.getId(), status);

        if (status == AccountStatus.INACTIVE) {
            revokeAll(AuthDomain.SHIPPER, shipper.getId());
            throw new BusinessException(HttpStatus.FORBIDDEN, ErrorCode.ACCOUNT_INACTIVE);
        }

        return new AccountTokenData(
                shipper.getId(),
                Set.of(),
                status.name()
        );
    }

    private AccountTokenData loadAdmin(
            Long accountId
    ) {
        AdminAccount admin =
                adminAccountRepository.findById(accountId)
                        .orElseThrow(() -> {
                            revokeAll(
                                    AuthDomain.ADMIN,
                                    accountId
                            );

                            return tokenInvalid();
                        });

        if (!admin.isActive()) {
            revokeAll(
                    AuthDomain.ADMIN,
                    admin.getId()
            );

            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_INACTIVE
            );
        }

        Set<String> roles =
                admin.getRoles().stream()
                        .map(AdminRole::getCode)
                        .collect(
                                Collectors.toUnmodifiableSet()
                        );

        return new AccountTokenData(
                admin.getId(),
                roles,
                AccountStatus.ACTIVE.name()
        );
    }

    private void rejectRestrictedRefresh(AuthDomain domain, Long accountId, AccountStatus status) {
        if (status == AccountStatus.SUSPENDED) {
            revokeAll(domain, accountId);
            throw new BusinessException(HttpStatus.FORBIDDEN, ErrorCode.ACCOUNT_SUSPENDED);
        }

        if (status == AccountStatus.BANNED) {
            revokeAll(domain, accountId);
            throw new BusinessException(HttpStatus.FORBIDDEN, ErrorCode.ACCOUNT_BANNED);
        }
    }


}