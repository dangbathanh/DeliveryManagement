package com.project.delivery.customer.internal.service;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.logging.SensitiveDataMasker;
import com.project.delivery.core.model.RedisCompareAndDeleteResult;
import com.project.delivery.core.model.RedisCompareAndSetResult;
import com.project.delivery.core.security.SecureTokenGenerator;
import com.project.delivery.core.service.RedisService;
import com.project.delivery.customer.internal.constant.CustomerRegistrationErrorCode;
import com.project.delivery.customer.internal.model.CustomerPendingRegistration;
import com.project.delivery.customer.internal.model.CustomerRegistrationData;
import com.project.delivery.customer.internal.model.CustomerRegistrationVerificationStatus;
import com.project.delivery.customer.internal.model.PendingRegistrationWriteResult;
import com.project.delivery.customer.internal.model.RegistrationOtpRotationResult;
import com.project.delivery.customer.internal.util.CustomerRegistrationRedisKeyFactory;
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
public class CustomerPendingRegistrationService {

    private final RedisService redisService;
    private final PasswordEncoder passwordEncoder;
    private final SecureTokenGenerator secureTokenGenerator;

    public PendingRegistrationWriteResult createOrUpdate(
            String normalizedEmail,
            CustomerRegistrationData latestData
    ) {
        String key = CustomerRegistrationRedisKeyFactory.pending(normalizedEmail);

        for (int attempt = 0;
             attempt < REGISTER_CAS_MAX_ATTEMPTS;
             attempt++) {

            Optional<CustomerPendingRegistration> current = redisService.get(
                    key,
                    CustomerPendingRegistration.class
            );

            if (current.isPresent()) {
                CustomerPendingRegistration expected = current.get();

                validatePendingIdentity(expected, normalizedEmail);

                Instant now = Instant.now();

                if (!now.isBefore(
                        expected.verificationState().registrationExpiredAt()
                )) {
                    RedisCompareAndDeleteResult deleteResult =
                            redisService.compareAndDelete(key, expected);

                    if (deleteResult == RedisCompareAndDeleteResult.MISMATCH) {
                        continue;
                    }

                    continue;
                }

                requirePendingVerification(expected);

                CustomerPendingRegistration updated =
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

            CustomerPendingRegistration candidate = CustomerPendingRegistration.start(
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
                "Customer registration pending state changed too many times"
        );
    }

    public CustomerPendingRegistration claimVerification(
            String normalizedEmail,
            String submittedOtp
    ) {
        String key = CustomerRegistrationRedisKeyFactory.pending(normalizedEmail);

        for (int attempt = 0;
             attempt < REGISTER_CAS_MAX_ATTEMPTS;
             attempt++) {

            CustomerPendingRegistration expected = getPending(normalizedEmail);
            Instant now = Instant.now();

            if (isRegistrationExpired(expected, now)) {
                RedisCompareAndDeleteResult deleteResult =
                        redisService.compareAndDelete(key, expected);

                if (deleteResult == RedisCompareAndDeleteResult.MISMATCH) {
                    continue;
                }

                throw new BusinessException(
                        CustomerRegistrationErrorCode.SESSION_EXPIRED
                );
            }

            validateVerificationAttempt(expected, now);

            boolean otpMatches = passwordEncoder.matches(
                    submittedOtp,
                    expected.verificationState().otpHash()
            );

            CustomerPendingRegistration updated =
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
                        CustomerRegistrationErrorCode.OTP_EXPIRED
                );
                case MISMATCH -> {
                    // Đọc lại snapshot mới sau register/resend/verify đồng thời.
                }
            }
        }

        throw new IllegalStateException(
                "Customer registration pending state changed too many times"
        );
    }

    public RegistrationOtpRotationResult rotateOtp(
            String normalizedEmail
    ) {
        String key = CustomerRegistrationRedisKeyFactory.pending(normalizedEmail);

        for (int attempt = 0;
             attempt < REGISTER_CAS_MAX_ATTEMPTS;
             attempt++) {

            CustomerPendingRegistration expected = getPending(normalizedEmail);
            Instant now = Instant.now();

            if (!now.isBefore(
                    expected.verificationState().registrationExpiredAt()
            )) {
                RedisCompareAndDeleteResult deleteResult =
                        redisService.compareAndDelete(key, expected);

                if (deleteResult == RedisCompareAndDeleteResult.MISMATCH) {
                    continue;
                }

                throw new BusinessException(
                        CustomerRegistrationErrorCode.SESSION_EXPIRED
                );
            }

            requirePendingVerification(expected);

            if (now.isBefore(
                    expected.verificationState().resendAvailableAt()
            )) {
                throw new BusinessException(
                        CustomerRegistrationErrorCode.OTP_RESEND_NOT_AVAILABLE
                );
            }

            if (expected.verificationState().resendCount()
                    >= REGISTER_MAX_RESEND) {
                throw new BusinessException(
                        CustomerRegistrationErrorCode.OTP_RESEND_EXCEEDED
                );
            }

            String rawOtp = secureTokenGenerator.generateSixDigitOtp();

            CustomerPendingRegistration updated = expected.withNewOtp(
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
                        CustomerRegistrationErrorCode.OTP_EXPIRED
                );
                case MISMATCH -> {
                    // Đọc lại cooldown/resendCount sau cập nhật đồng thời.
                }
            }
        }

        throw new IllegalStateException(
                "Customer registration pending state changed too many times"
        );
    }

    public void releaseVerification(
            CustomerPendingRegistration claimed
    ) {
        CustomerPendingRegistration restored = claimed.releaseVerificationClaim();

        RedisCompareAndSetResult releaseResult =
                redisService.compareAndSetKeepTtl(
                        CustomerRegistrationRedisKeyFactory.pending(
                                claimed.normalizedEmail()
                        ),
                        claimed,
                        restored
                );

        if (releaseResult != RedisCompareAndSetResult.UPDATED) {
            log.warn(
                    "Customer registration claim could not be released. email={}, result={}",
                    SensitiveDataMasker.maskEmail(claimed.normalizedEmail()),
                    releaseResult
            );
        }
    }

    public void consume(
            CustomerPendingRegistration claimed
    ) {
        RedisCompareAndDeleteResult cleanupResult =
                redisService.compareAndDelete(
                        CustomerRegistrationRedisKeyFactory.pending(
                                claimed.normalizedEmail()
                        ),
                        claimed
                );

        if (cleanupResult == RedisCompareAndDeleteResult.MISMATCH) {
            log.warn(
                    "Committed customer registration claim changed before cleanup. email={}",
                    SensitiveDataMasker.maskEmail(claimed.normalizedEmail())
            );
        }
    }

    public void removeCreated(
            CustomerPendingRegistration created
    ) {
        RedisCompareAndDeleteResult cleanupResult =
                redisService.compareAndDelete(
                        CustomerRegistrationRedisKeyFactory.pending(
                                created.normalizedEmail()
                        ),
                        created
                );

        if (cleanupResult == RedisCompareAndDeleteResult.MISMATCH) {
            log.warn(
                    "Created customer registration changed before email failure cleanup. email={}",
                    SensitiveDataMasker.maskEmail(created.normalizedEmail())
            );
        }
    }

    private boolean isRegistrationExpired(
            CustomerPendingRegistration pending,
            Instant now
    ) {
        return !now.isBefore(
                pending.verificationState().registrationExpiredAt()
        );
    }

    private void validateVerificationAttempt(
            CustomerPendingRegistration pending,
            Instant now
    ) {
        requirePendingVerification(pending);

        if (!now.isBefore(
                pending.verificationState().otpExpiredAt()
        )) {
            throw new BusinessException(
                    CustomerRegistrationErrorCode.OTP_EXPIRED
            );
        }

        if (pending.verificationState().attemptCount()
                >= REGISTER_MAX_ATTEMPT) {
            throw new BusinessException(
                    CustomerRegistrationErrorCode.OTP_BLOCKED
            );
        }
    }

    private CustomerPendingRegistration createVerificationUpdate(
            CustomerPendingRegistration expected,
            boolean otpMatches
    ) {
        return otpMatches
                ? expected.beginVerification()
                : expected.withWrongAttempt();
    }

    private CustomerPendingRegistration handlePersistedVerificationAttempt(
            CustomerPendingRegistration expected,
            CustomerPendingRegistration updated,
            boolean otpMatches
    ) {
        if (otpMatches) {
            return updated;
        }

        log.warn(
                "Customer registration OTP rejected. email={}, attemptCount={}",
                SensitiveDataMasker.maskEmail(expected.normalizedEmail()),
                updated.verificationState().attemptCount()
        );

        throw new BusinessException(
                CustomerRegistrationErrorCode.OTP_INVALID
        );
    }

    private CustomerPendingRegistration getPending(
            String normalizedEmail
    ) {
        CustomerPendingRegistration pending = redisService.get(
                        CustomerRegistrationRedisKeyFactory.pending(normalizedEmail),
                        CustomerPendingRegistration.class
                )
                .orElseThrow(
                        () -> new BusinessException(
                                CustomerRegistrationErrorCode.OTP_EXPIRED
                        )
                );

        validatePendingIdentity(pending, normalizedEmail);
        return pending;
    }

    private void requirePendingVerification(
            CustomerPendingRegistration pending
    ) {
        if (pending.verificationState().status()
                != CustomerRegistrationVerificationStatus.PENDING) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    CustomerRegistrationErrorCode.VERIFICATION_IN_PROGRESS
            );
        }
    }

    private void validatePendingIdentity(
            CustomerPendingRegistration pending,
            String normalizedEmail
    ) {
        if (pending.accountType() != AccountType.CUSTOMER
                || !pending.normalizedEmail().equals(normalizedEmail)) {
            throw new IllegalStateException(
                    "Customer registration pending identity mismatch"
            );
        }
    }

}
