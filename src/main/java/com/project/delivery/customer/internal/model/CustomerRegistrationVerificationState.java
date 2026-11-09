package com.project.delivery.customer.internal.model;

import java.time.Instant;
import java.util.Objects;

import static com.project.delivery.core.constant.BaseConstant.REGISTER_OTP_TTL;
import static com.project.delivery.core.constant.BaseConstant.REGISTER_RESEND_COOLDOWN;
import static com.project.delivery.core.constant.BaseConstant.REGISTER_SESSION_TTL;

public record CustomerRegistrationVerificationState(
        String otpHash,
        int attemptCount,
        int resendCount,
        Instant otpExpiredAt,
        Instant resendAvailableAt,
        Instant registrationExpiredAt,
        CustomerRegistrationVerificationStatus status
) {

    public CustomerRegistrationVerificationState {
        if (otpHash == null || otpHash.isBlank()) {
            throw new IllegalArgumentException(
                    "Customer registration OTP hash must not be blank"
            );
        }

        if (attemptCount < 0 || resendCount < 0) {
            throw new IllegalArgumentException(
                    "Customer registration counters must not be negative"
            );
        }

        Objects.requireNonNull(
                otpExpiredAt,
                "Customer registration OTP expiration must not be null"
        );
        Objects.requireNonNull(
                resendAvailableAt,
                "Customer registration resend availability must not be null"
        );
        Objects.requireNonNull(
                registrationExpiredAt,
                "Customer registration expiration must not be null"
        );
        Objects.requireNonNull(
                status,
                "Customer registration verification status must not be null"
        );
    }

    public static CustomerRegistrationVerificationState start(
            String otpHash,
            Instant now
    ) {
        Objects.requireNonNull(
                now,
                "Customer registration start time must not be null"
        );

        return new CustomerRegistrationVerificationState(
                otpHash,
                0,
                0,
                now.plus(REGISTER_OTP_TTL),
                now.plus(REGISTER_RESEND_COOLDOWN),
                now.plus(REGISTER_SESSION_TTL),
                CustomerRegistrationVerificationStatus.PENDING
        );
    }

    public CustomerRegistrationVerificationState withWrongAttempt() {
        requirePending();

        return new CustomerRegistrationVerificationState(
                otpHash,
                attemptCount + 1,
                resendCount,
                otpExpiredAt,
                resendAvailableAt,
                registrationExpiredAt,
                status
        );
    }

    public CustomerRegistrationVerificationState withNewOtp(
            String newOtpHash,
            Instant now
    ) {
        requirePending();

        return new CustomerRegistrationVerificationState(
                newOtpHash,
                attemptCount,
                resendCount + 1,
                now.plus(REGISTER_OTP_TTL),
                now.plus(REGISTER_RESEND_COOLDOWN),
                registrationExpiredAt,
                status
        );
    }

    public CustomerRegistrationVerificationState beginVerification() {
        requirePending();

        return new CustomerRegistrationVerificationState(
                otpHash,
                attemptCount,
                resendCount,
                otpExpiredAt,
                resendAvailableAt,
                registrationExpiredAt,
                CustomerRegistrationVerificationStatus.VERIFYING
        );
    }

    public CustomerRegistrationVerificationState releaseVerificationClaim() {
        if (status != CustomerRegistrationVerificationStatus.VERIFYING) {
            throw new IllegalStateException(
                    "Customer registration verification is not in progress"
            );
        }

        return new CustomerRegistrationVerificationState(
                otpHash,
                attemptCount,
                resendCount,
                otpExpiredAt,
                resendAvailableAt,
                registrationExpiredAt,
                CustomerRegistrationVerificationStatus.PENDING
        );
    }

    private void requirePending() {
        if (status != CustomerRegistrationVerificationStatus.PENDING) {
            throw new IllegalStateException(
                    "Customer registration verification is already in progress"
            );
        }
    }
}
