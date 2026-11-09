package com.project.delivery.shipper.internal.service;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.logging.SensitiveDataMasker;
import com.project.delivery.core.model.RedisCompareAndDeleteResult;
import com.project.delivery.core.model.RedisCompareAndSetResult;
import com.project.delivery.core.security.SecureTokenGenerator;
import com.project.delivery.core.service.RedisService;
import com.project.delivery.shipper.internal.constant.ShipperRegistrationErrorCode;
import com.project.delivery.shipper.internal.model.PendingRegistrationWriteResult;
import com.project.delivery.shipper.internal.model.RegistrationOtpRotationResult;
import com.project.delivery.shipper.internal.model.ShipperPendingRegistration;
import com.project.delivery.shipper.internal.model.ShipperRegistrationData;
import com.project.delivery.shipper.internal.model.ShipperRegistrationVerificationStatus;
import com.project.delivery.shipper.internal.util.ShipperRegistrationRedisKeyFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

import static com.project.delivery.core.constant.BaseConstant.REGISTER_CAS_MAX_ATTEMPTS;
import static com.project.delivery.core.constant.BaseConstant.REGISTER_MAX_ATTEMPT;
import static com.project.delivery.core.constant.BaseConstant.REGISTER_MAX_RESEND;
import static com.project.delivery.core.constant.BaseConstant.REGISTER_SESSION_TTL;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShipperPendingRegistrationService {

    private final RedisService redisService;
    private final PasswordEncoder passwordEncoder;
    private final SecureTokenGenerator secureTokenGenerator;

    public PendingRegistrationWriteResult createOrUpdate(
            String normalizedEmail,
            ShipperRegistrationData latestData
    ) {
        String key = ShipperRegistrationRedisKeyFactory.pending(
                normalizedEmail
        );

        for (int attempt = 0;
             attempt < REGISTER_CAS_MAX_ATTEMPTS;
             attempt++) {

            Optional<ShipperPendingRegistration> current = redisService.get(
                    key,
                    ShipperPendingRegistration.class
            );

            if (current.isPresent()) {
                ShipperPendingRegistration expected = current.get();

                validatePendingIdentity(expected, normalizedEmail);

                Instant now = Instant.now();

                if (isRegistrationExpired(expected, now)) {
                    RedisCompareAndDeleteResult deleteResult =
                            redisService.compareAndDelete(key, expected);

                    if (deleteResult == RedisCompareAndDeleteResult.MISMATCH) {
                        continue;
                    }

                    continue;
                }

                requirePendingVerification(expected);

                ShipperPendingRegistration updated =
                        expected.updateRegistrationData(latestData);

                RedisCompareAndSetResult updateResult =
                        redisService.compareAndSetKeepTtl(
                                key,
                                expected,
                                updated
                        );

                switch (updateResult) {
                    case UPDATED -> {
                        return PendingRegistrationWriteResult.updated(updated);
                    }
                    case NOT_FOUND, MISMATCH -> {
                        continue;
                    }
                }
            }

            String rawOtp = secureTokenGenerator.generateSixDigitOtp();

            ShipperPendingRegistration candidate =
                    ShipperPendingRegistration.start(
                            AccountType.SHIPPER,
                            normalizedEmail,
                            latestData,
                            passwordEncoder.encode(rawOtp),
                            Instant.now()
                    );

            boolean created = redisService.setIfAbsent(
                    key,
                    candidate,
                    REGISTER_SESSION_TTL
            );

            if (created) {
                return PendingRegistrationWriteResult.created(
                        candidate,
                        rawOtp
                );
            }
        }

        throw new IllegalStateException(
                "Registration pending state changed too many times"
        );
    }

    public ShipperPendingRegistration claimVerification(
            String normalizedEmail,
            String submittedOtp
    ) {
        String key = ShipperRegistrationRedisKeyFactory.pending(
                normalizedEmail
        );

        for (int attempt = 0;
             attempt < REGISTER_CAS_MAX_ATTEMPTS;
             attempt++) {

            ShipperPendingRegistration expected = getPending(normalizedEmail);
            Instant now = Instant.now();

            if (isRegistrationExpired(expected, now)) {
                RedisCompareAndDeleteResult deleteResult =
                        redisService.compareAndDelete(key, expected);

                if (deleteResult == RedisCompareAndDeleteResult.MISMATCH) {
                    continue;
                }

                throw new BusinessException(
                        ShipperRegistrationErrorCode.SESSION_EXPIRED
                );
            }

            validateVerificationAttempt(expected, now);

            boolean otpMatches = passwordEncoder.matches(
                    submittedOtp,
                    expected.verificationState().otpHash()
            );

            ShipperPendingRegistration updated =
                    createVerificationUpdate(expected, otpMatches);

            RedisCompareAndSetResult updateResult =
                    redisService.compareAndSetKeepTtl(
                            key,
                            expected,
                            updated
                    );

            switch (updateResult) {
                case UPDATED -> {
                    return handlePersistedVerificationAttempt(
                            expected,
                            updated,
                            otpMatches
                    );
                }
                case NOT_FOUND -> throw new BusinessException(
                        ShipperRegistrationErrorCode.OTP_EXPIRED
                );
                case MISMATCH -> {
                    // Đọc lại snapshot mới sau register/resend/verify đồng thời.
                }
            }
        }

        throw new IllegalStateException(
                "Registration pending state changed too many times"
        );
    }

    public RegistrationOtpRotationResult rotateOtp(
            String normalizedEmail
    ) {
        String key = ShipperRegistrationRedisKeyFactory.pending(
                normalizedEmail
        );

        for (int attempt = 0;
             attempt < REGISTER_CAS_MAX_ATTEMPTS;
             attempt++) {

            ShipperPendingRegistration expected = getPending(normalizedEmail);
            Instant now = Instant.now();

            if (isRegistrationExpired(expected, now)) {
                RedisCompareAndDeleteResult deleteResult =
                        redisService.compareAndDelete(key, expected);

                if (deleteResult == RedisCompareAndDeleteResult.MISMATCH) {
                    continue;
                }

                throw new BusinessException(
                        ShipperRegistrationErrorCode.SESSION_EXPIRED
                );
            }

            requirePendingVerification(expected);

            if (now.isBefore(
                    expected.verificationState().resendAvailableAt()
            )) {
                throw new BusinessException(
                        ShipperRegistrationErrorCode.OTP_RESEND_NOT_AVAILABLE
                );
            }

            if (expected.verificationState().resendCount()
                    >= REGISTER_MAX_RESEND) {
                throw new BusinessException(
                        ShipperRegistrationErrorCode.OTP_RESEND_EXCEEDED
                );
            }

            String rawOtp = secureTokenGenerator.generateSixDigitOtp();

            ShipperPendingRegistration updated = expected.withNewOtp(
                    passwordEncoder.encode(rawOtp),
                    now
            );

            RedisCompareAndSetResult updateResult =
                    redisService.compareAndSetKeepTtl(
                            key,
                            expected,
                            updated
                    );

            switch (updateResult) {
                case UPDATED -> {
                    return new RegistrationOtpRotationResult(
                            updated,
                            rawOtp
                    );
                }
                case NOT_FOUND -> throw new BusinessException(
                        ShipperRegistrationErrorCode.OTP_EXPIRED
                );
                case MISMATCH -> {
                    // Đọc lại cooldown/resendCount sau cập nhật đồng thời.
                }
            }
        }

        throw new IllegalStateException(
                "Registration pending state changed too many times"
        );
    }

    public void releaseVerification(
            ShipperPendingRegistration claimed
    ) {
        ShipperPendingRegistration restored =
                claimed.releaseVerificationClaim();

        RedisCompareAndSetResult releaseResult =
                redisService.compareAndSetKeepTtl(
                        ShipperRegistrationRedisKeyFactory.pending(
                                claimed.normalizedEmail()
                        ),
                        claimed,
                        restored
                );

        switch (releaseResult) {
            case UPDATED -> {
                // Phiên quay về PENDING và có thể verify lại.
            }
            case NOT_FOUND -> log.warn(
                    "Registration verification claim no longer exists. accountType={}, email={}",
                    claimed.accountType(),
                    SensitiveDataMasker.maskEmail(claimed.normalizedEmail())
            );
            case MISMATCH -> log.warn(
                    "Registration verification claim changed before release. accountType={}, email={}",
                    claimed.accountType(),
                    SensitiveDataMasker.maskEmail(claimed.normalizedEmail())
            );
        }
    }

    public void consume(
            ShipperPendingRegistration claimed
    ) {
        RedisCompareAndDeleteResult cleanupResult =
                redisService.compareAndDelete(
                        ShipperRegistrationRedisKeyFactory.pending(
                                claimed.normalizedEmail()
                        ),
                        claimed
                );

        if (cleanupResult == RedisCompareAndDeleteResult.MISMATCH) {
            log.warn(
                    "Committed registration claim changed before cleanup. accountType={}, email={}",
                    claimed.accountType(),
                    SensitiveDataMasker.maskEmail(claimed.normalizedEmail())
            );
        }
    }

    public void removeCreated(
            ShipperPendingRegistration created
    ) {
        RedisCompareAndDeleteResult cleanupResult =
                redisService.compareAndDelete(
                        ShipperRegistrationRedisKeyFactory.pending(
                                created.normalizedEmail()
                        ),
                        created
                );

        if (cleanupResult == RedisCompareAndDeleteResult.MISMATCH) {
            log.warn(
                    "Created registration changed before email failure cleanup. accountType={}, email={}",
                    created.accountType(),
                    SensitiveDataMasker.maskEmail(created.normalizedEmail())
            );
        }
    }

    private boolean isRegistrationExpired(
            ShipperPendingRegistration pending,
            Instant now
    ) {
        return !now.isBefore(
                pending.verificationState().registrationExpiredAt()
        );
    }

    private void validateVerificationAttempt(
            ShipperPendingRegistration pending,
            Instant now
    ) {
        requirePendingVerification(pending);

        if (!now.isBefore(
                pending.verificationState().otpExpiredAt()
        )) {
            throw new BusinessException(
                    ShipperRegistrationErrorCode.OTP_EXPIRED
            );
        }

        if (pending.verificationState().attemptCount()
                >= REGISTER_MAX_ATTEMPT) {
            throw new BusinessException(
                    ShipperRegistrationErrorCode.OTP_BLOCKED
            );
        }
    }

    private ShipperPendingRegistration createVerificationUpdate(
            ShipperPendingRegistration expected,
            boolean otpMatches
    ) {
        return otpMatches
                ? expected.beginVerification()
                : expected.withWrongAttempt();
    }

    private ShipperPendingRegistration handlePersistedVerificationAttempt(
            ShipperPendingRegistration expected,
            ShipperPendingRegistration updated,
            boolean otpMatches
    ) {
        if (otpMatches) {
            return updated;
        }

        log.warn(
                "OTP verification rejected. accountType={}, email={}, attemptCount={}",
                AccountType.SHIPPER,
                SensitiveDataMasker.maskEmail(expected.normalizedEmail()),
                updated.verificationState().attemptCount()
        );

        throw new BusinessException(
                ShipperRegistrationErrorCode.OTP_INVALID
        );
    }

    private ShipperPendingRegistration getPending(
            String normalizedEmail
    ) {
        ShipperPendingRegistration pending = redisService.get(
                        ShipperRegistrationRedisKeyFactory.pending(
                                normalizedEmail
                        ),
                        ShipperPendingRegistration.class
                )
                .orElseThrow(
                        () -> new BusinessException(
                                ShipperRegistrationErrorCode.OTP_EXPIRED
                        )
                );

        validatePendingIdentity(pending, normalizedEmail);
        return pending;
    }

    private void requirePendingVerification(
            ShipperPendingRegistration pending
    ) {
        if (pending.verificationState().status()
                != ShipperRegistrationVerificationStatus.PENDING) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ShipperRegistrationErrorCode.VERIFICATION_IN_PROGRESS
            );
        }
    }

    private void validatePendingIdentity(
            ShipperPendingRegistration pending,
            String normalizedEmail
    ) {
        if (pending.accountType() != AccountType.SHIPPER
                || !pending.normalizedEmail().equals(normalizedEmail)) {
            throw new IllegalStateException(
                    "Registration pending identity mismatch"
            );
        }
    }
}
