package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.auth.api.service.RefreshSessionService;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.model.RedisCompareAndDeleteResult;
import com.project.delivery.core.model.RedisCompareAndSetResult;
import com.project.delivery.core.security.SecureTokenGenerator;
import com.project.delivery.core.service.RedisService;
import com.project.delivery.core.util.AccountInputNormalizer;
import com.project.delivery.core.util.Sha256TokenHasher;
import com.project.delivery.shipper.api.dto.request.ShipperForgotPasswordRequest;
import com.project.delivery.shipper.api.dto.request.ShipperResetPasswordRequest;
import com.project.delivery.shipper.api.dto.request.ShipperVerifyPasswordResetOtpRequest;
import com.project.delivery.shipper.api.dto.response.ShipperPasswordResetTokenResponse;
import com.project.delivery.shipper.api.service.ShipperPasswordService;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.constant.ShipperPasswordResetErrorCode;
import com.project.delivery.shipper.internal.model.ShipperPasswordResetAuthorization;
import com.project.delivery.shipper.internal.model.ShipperPasswordResetOtpSession;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import com.project.delivery.shipper.internal.service.ShipperPasswordResetTransactionalService;
import com.project.delivery.shipper.internal.service.ShipperPasswordResetOtpEmailService;
import com.project.delivery.shipper.internal.util.ShipperPasswordResetRedisKeyFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import static com.project.delivery.core.constant.BaseConstant.PASSWORD_RESET_MAX_ATTEMPT;
import static com.project.delivery.core.constant.BaseConstant.PASSWORD_RESET_MAX_RESEND;
import static com.project.delivery.core.constant.BaseConstant.PASSWORD_RESET_OTP_TTL;
import static com.project.delivery.core.constant.BaseConstant.PASSWORD_RESET_RESEND_COOLDOWN;
import static com.project.delivery.core.constant.BaseConstant.PASSWORD_RESET_SESSION_TTL;
import static com.project.delivery.core.constant.BaseConstant.PASSWORD_RESET_TOKEN_BYTE_LENGTH;
import static com.project.delivery.core.constant.BaseConstant.PASSWORD_RESET_TOKEN_TTL;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShipperPasswordServiceImpl implements ShipperPasswordService {

    private static final int REQUEST_CAS_MAX_ATTEMPTS = 5;
    private static final int TOKEN_CREATE_MAX_ATTEMPTS = 3;

    private final ShipperRepository shipperRepository;
    private final RedisService redisService;
    private final PasswordEncoder passwordEncoder;
    private final Sha256TokenHasher tokenHasher;
    private final SecureTokenGenerator secureTokenGenerator;
    private final ShipperPasswordResetOtpEmailService emailService;
    private final ShipperPasswordResetTransactionalService
            shipperPasswordResetTransactionalService;
    private final RefreshSessionService refreshSessionService;

    @Override
    public void requestResetOtp(
            ShipperForgotPasswordRequest request,
            Locale locale
    ) {
        String email = AccountInputNormalizer.email(request.email());

        Optional<Long> shipperId = shipperRepository.findByEmail(email)
                .map(Shipper::getId);

        if (shipperId.isEmpty()) {
            return;
        }

        String redisKey = ShipperPasswordResetRedisKeyFactory.pending(email);

        for (int attempt = 0;
             attempt < REQUEST_CAS_MAX_ATTEMPTS;
             attempt++) {
            Instant now = Instant.now();

            ShipperPasswordResetOtpSession currentSession = redisService.get(
                            redisKey,
                            ShipperPasswordResetOtpSession.class
                    )
                    .orElse(null);

            if (currentSession == null) {
                if (createOtpSession(
                        redisKey,
                        shipperId.get(),
                        email,
                        locale,
                        now
                )) {
                    return;
                }

                continue;
            }

            if (!isCurrentShipperSession(
                    currentSession,
                    shipperId.get(),
                    email
            )) {
                redisService.compareAndDelete(redisKey, currentSession);
                continue;
            }

            if (!now.isBefore(currentSession.sessionExpiresAt())) {
                redisService.compareAndDelete(redisKey, currentSession);
                continue;
            }

            if (now.isBefore(currentSession.resendAvailableAt())
                    || currentSession.resendCount()
                    >= PASSWORD_RESET_MAX_RESEND
                    || currentSession.attemptCount()
                    >= PASSWORD_RESET_MAX_ATTEMPT) {
                return;
            }

            if (resendOtp(
                    redisKey,
                    currentSession,
                    locale,
                    now
            )) {
                return;
            }
        }

        log.warn(
                "Shipper password reset request reached CAS retry limit. shipperId={}",
                shipperId.get()
        );
    }

    @Override
    public ShipperPasswordResetTokenResponse verifyResetOtp(
            ShipperVerifyPasswordResetOtpRequest request
    ) {
        String email = AccountInputNormalizer.email(request.email());
        String pendingKey = ShipperPasswordResetRedisKeyFactory.pending(email);

        ShipperPasswordResetOtpSession session = redisService.get(
                        pendingKey,
                        ShipperPasswordResetOtpSession.class
                )
                .orElseThrow(this::resetSessionInvalid);

        Instant now = Instant.now();

        if (!email.equals(session.email())) {
            redisService.compareAndDelete(pendingKey, session);
            throw resetSessionInvalid();
        }

        if (!now.isBefore(session.sessionExpiresAt())) {
            redisService.compareAndDelete(pendingKey, session);
            throw resetSessionInvalid();
        }

        if (session.attemptCount() >= PASSWORD_RESET_MAX_ATTEMPT) {
            throw new BusinessException(
                    ShipperPasswordResetErrorCode.OTP_BLOCKED
            );
        }

        if (!now.isBefore(session.otpExpiredAt())) {
            throw new BusinessException(
                    ShipperPasswordResetErrorCode.OTP_EXPIRED
            );
        }

        if (!passwordEncoder.matches(
                request.otp(),
                session.otpHash()
        )) {
            handleWrongOtp(pendingKey, session);
        }

        Shipper shipper = shipperRepository.findById(session.accountId())
                .filter(currentShipper -> Objects.equals(
                        currentShipper.getEmail(),
                        email
                ))
                .orElseThrow(this::resetSessionInvalid);

        String passwordHashFingerprint = tokenHasher.hash(
                shipper.getPassword()
        );

        CreatedResetAuthorization createdAuthorization =
                createResetAuthorization(
                        session,
                        passwordHashFingerprint,
                        now
                );

        RedisCompareAndDeleteResult consumeResult =
                redisService.compareAndDelete(
                        pendingKey,
                        session
                );

        if (consumeResult != RedisCompareAndDeleteResult.DELETED) {
            redisService.compareAndDelete(
                    createdAuthorization.redisKey(),
                    createdAuthorization.authorization()
            );
            throw resetSessionInvalid();
        }

        log.info(
                "Shipper password reset OTP verified. shipperId={}",
                session.accountId()
        );

        return new ShipperPasswordResetTokenResponse(
                createdAuthorization.rawToken(),
                PASSWORD_RESET_TOKEN_TTL.toSeconds()
        );
    }

    @Override
    public void resetPassword(ShipperResetPasswordRequest request) {
        if (!Objects.equals(
                request.newPassword(),
                request.confirmPassword()
        )) {
            throw new BusinessException(
                    ShipperPasswordResetErrorCode.PASSWORD_CONFIRMATION_MISMATCH
            );
        }

        String tokenHash = tokenHasher.hash(request.resetToken());
        String redisKey = ShipperPasswordResetRedisKeyFactory.authorization(
                tokenHash
        );

        ShipperPasswordResetAuthorization availableAuthorization =
                redisService.get(
                                redisKey,
                                ShipperPasswordResetAuthorization.class
                        )
                        .filter(authorization -> authorization.state()
                                == ShipperPasswordResetAuthorization.State.AVAILABLE)
                        .orElseThrow(this::resetTokenInvalid);

        ShipperPasswordResetAuthorization processingAuthorization =
                availableAuthorization.startProcessing();

        RedisCompareAndSetResult claimResult =
                redisService.compareAndSetKeepTtl(
                        redisKey,
                        availableAuthorization,
                        processingAuthorization
                );

        if (claimResult != RedisCompareAndSetResult.UPDATED) {
            throw resetTokenInvalid();
        }

        boolean passwordUpdated;

        try {
            String encodedPassword = passwordEncoder.encode(
                    request.newPassword()
            );

            passwordUpdated = shipperPasswordResetTransactionalService
                    .updatePasswordIfAuthorizationIsValid(
                            processingAuthorization,
                            encodedPassword
                    );
        } catch (RuntimeException exception) {
            releaseAuthorizationClaim(
                    redisKey,
                    processingAuthorization,
                    availableAuthorization,
                    exception
            );
            throw exception;
        }

        if (!passwordUpdated) {
            redisService.compareAndDelete(
                    redisKey,
                    processingAuthorization
            );
            throw resetTokenInvalid();
        }

        /*
         * Transaction đổi password đã commit trước khi đến đây.
         */
        refreshSessionService.revokeAllSessions(
                AccountType.SHIPPER,
                processingAuthorization.shipperId()
        );

        RedisCompareAndDeleteResult consumeResult =
                redisService.compareAndDelete(
                        redisKey,
                        processingAuthorization
                );

        if (consumeResult == RedisCompareAndDeleteResult.MISMATCH) {
            throw new IllegalStateException(
                    "Shipper password reset authorization cleanup failed"
            );
        }

        log.info(
                "Shipper password reset completed. shipperId={}",
                processingAuthorization.shipperId()
        );
    }

    private boolean createOtpSession(
            String redisKey,
            Long shipperId,
            String email,
            Locale locale,
            Instant now
    ) {
        String rawOtp = secureTokenGenerator.generateSixDigitOtp();

        ShipperPasswordResetOtpSession session =
                new ShipperPasswordResetOtpSession(
                        shipperId,
                        email,
                        passwordEncoder.encode(rawOtp),
                        0,
                        0,
                        now.plus(PASSWORD_RESET_OTP_TTL),
                        now.plus(PASSWORD_RESET_RESEND_COOLDOWN),
                        now.plus(PASSWORD_RESET_SESSION_TTL)
                );

        boolean created = redisService.setIfAbsent(
                redisKey,
                session,
                PASSWORD_RESET_SESSION_TTL
        );

        if (!created) {
            return false;
        }

        try {
            emailService.sendPasswordResetOtp(
                    email,
                    rawOtp,
                    locale
            );

            log.info(
                    "Shipper password reset OTP session created. shipperId={}",
                    shipperId
            );
        } catch (RuntimeException exception) {
            try {
                redisService.compareAndDelete(redisKey, session);
            } catch (RuntimeException cleanupException) {
                exception.addSuppressed(cleanupException);
            }

            log.error(
                    "Failed to send initial shipper password reset OTP. shipperId={}",
                    shipperId,
                    exception
            );
        }

        return true;
    }

    private boolean resendOtp(
            String redisKey,
            ShipperPasswordResetOtpSession currentSession,
            Locale locale,
            Instant now
    ) {
        String rawOtp = secureTokenGenerator.generateSixDigitOtp();

        ShipperPasswordResetOtpSession updatedSession =
                currentSession.withNewOtp(
                        passwordEncoder.encode(rawOtp),
                        now.plus(PASSWORD_RESET_OTP_TTL),
                        now.plus(PASSWORD_RESET_RESEND_COOLDOWN)
                );

        RedisCompareAndSetResult result = redisService.compareAndSetKeepTtl(
                redisKey,
                currentSession,
                updatedSession
        );

        if (result != RedisCompareAndSetResult.UPDATED) {
            return false;
        }

        try {
            emailService.sendPasswordResetOtp(
                    updatedSession.email(),
                    rawOtp,
                    locale
            );

            log.info(
                    "Shipper password reset OTP resent. shipperId={} resendCount={}",
                    updatedSession.accountId(),
                    updatedSession.resendCount()
            );
        } catch (RuntimeException exception) {
            /*
             * SMTP có thể đã nhận thư trước khi client nhận lỗi.
             * Giữ session mới để OTP đã gửi không bị vô hiệu hóa.
             */
            log.error(
                    "Failed to resend shipper password reset OTP. shipperId={}",
                    updatedSession.accountId(),
                    exception
            );
        }

        return true;
    }

    private boolean isCurrentShipperSession(
            ShipperPasswordResetOtpSession session,
            Long shipperId,
            String email
    ) {
        return shipperId.equals(session.accountId())
                && email.equals(session.email());
    }

    private void handleWrongOtp(
            String redisKey,
            ShipperPasswordResetOtpSession currentSession
    ) {
        ShipperPasswordResetOtpSession updatedSession =
                currentSession.withWrongAttempt();

        RedisCompareAndSetResult result = redisService.compareAndSetKeepTtl(
                redisKey,
                currentSession,
                updatedSession
        );

        if (result != RedisCompareAndSetResult.UPDATED) {
            throw resetSessionInvalid();
        }

        log.warn(
                "Shipper password reset OTP rejected. shipperId={} attemptCount={}",
                updatedSession.accountId(),
                updatedSession.attemptCount()
        );

        if (updatedSession.attemptCount()
                >= PASSWORD_RESET_MAX_ATTEMPT) {
            throw new BusinessException(
                    ShipperPasswordResetErrorCode.OTP_BLOCKED
            );
        }

        throw new BusinessException(
                ShipperPasswordResetErrorCode.OTP_INVALID
        );
    }

    private CreatedResetAuthorization createResetAuthorization(
            ShipperPasswordResetOtpSession session,
            String passwordHashFingerprint,
            Instant now
    ) {
        ShipperPasswordResetAuthorization authorization =
                ShipperPasswordResetAuthorization.available(
                        session.accountId(),
                        session.email(),
                        passwordHashFingerprint,
                        now
                );

        for (int attempt = 0;
             attempt < TOKEN_CREATE_MAX_ATTEMPTS;
             attempt++) {
            String rawToken = secureTokenGenerator.generateUrlSafeToken(
                    PASSWORD_RESET_TOKEN_BYTE_LENGTH
            );
            String tokenHash = tokenHasher.hash(rawToken);
            String redisKey = ShipperPasswordResetRedisKeyFactory.authorization(
                    tokenHash
            );

            boolean created = redisService.setIfAbsent(
                    redisKey,
                    authorization,
                    PASSWORD_RESET_TOKEN_TTL
            );

            if (created) {
                return new CreatedResetAuthorization(
                        rawToken,
                        redisKey,
                        authorization
                );
            }
        }

        throw new BusinessException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                ErrorCode.SYSTEM_ERROR
        );
    }

    private void releaseAuthorizationClaim(
            String redisKey,
            ShipperPasswordResetAuthorization processingAuthorization,
            ShipperPasswordResetAuthorization availableAuthorization,
            RuntimeException originalException
    ) {
        try {
            RedisCompareAndSetResult releaseResult =
                    redisService.compareAndSetKeepTtl(
                            redisKey,
                            processingAuthorization,
                            availableAuthorization
                    );

            if (releaseResult != RedisCompareAndSetResult.UPDATED) {
                originalException.addSuppressed(
                        new IllegalStateException(
                                "Shipper password reset authorization claim release failed"
                        )
                );
            }
        } catch (RuntimeException releaseException) {
            originalException.addSuppressed(releaseException);
        }
    }

    private BusinessException resetSessionInvalid() {
        return new BusinessException(
                ShipperPasswordResetErrorCode.SESSION_INVALID
        );
    }

    private BusinessException resetTokenInvalid() {
        return new BusinessException(
                HttpStatus.UNAUTHORIZED,
                ShipperPasswordResetErrorCode.TOKEN_INVALID
        );
    }

    private record CreatedResetAuthorization(
            String rawToken,
            String redisKey,
            ShipperPasswordResetAuthorization authorization
    ) {
    }
}
