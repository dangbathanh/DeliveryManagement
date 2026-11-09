package com.project.delivery.shipper.internal.model;

import java.time.Instant;
import java.util.Objects;

import static com.project.delivery.core.constant.BaseConstant.REGISTER_OTP_TTL;
import static com.project.delivery.core.constant.BaseConstant.REGISTER_RESEND_COOLDOWN;
import static com.project.delivery.core.constant.BaseConstant.REGISTER_SESSION_TTL;

public record ShipperRegistrationVerificationState(
        String otpHash,
        int attemptCount,
        int resendCount,
        Instant otpExpiredAt,
        Instant resendAvailableAt,
        Instant registrationExpiredAt,
        ShipperRegistrationVerificationStatus status
) {

    public ShipperRegistrationVerificationState {
        if (otpHash == null || otpHash.isBlank()) {
            throw new IllegalArgumentException(
                    "Registration OTP hash must not be blank"
            );
        }

        if (attemptCount < 0 || resendCount < 0) {
            throw new IllegalArgumentException(
                    "Registration counters must not be negative"
            );
        }

        Objects.requireNonNull(
                otpExpiredAt,
                "OTP expiration must not be null"
        );

        Objects.requireNonNull(
                resendAvailableAt,
                "Resend availability must not be null"
        );

        Objects.requireNonNull(
                registrationExpiredAt,
                "Registration expiration must not be null"
        );

        Objects.requireNonNull(
                status,
                "Registration verification status must not be null"
        );
    }

    public static ShipperRegistrationVerificationState start(
            String otpHash,
            Instant now
    ) {
        Objects.requireNonNull(
                now,
                "Registration start time must not be null"
        );

        return new ShipperRegistrationVerificationState(
                otpHash,
                0,
                0,
                now.plus(REGISTER_OTP_TTL),
                now.plus(REGISTER_RESEND_COOLDOWN),
                now.plus(REGISTER_SESSION_TTL),
                ShipperRegistrationVerificationStatus.PENDING
        );
    }

    public ShipperRegistrationVerificationState withWrongAttempt() {
        requirePending();

        return new ShipperRegistrationVerificationState(
                otpHash,
                attemptCount + 1,
                resendCount,
                otpExpiredAt,
                resendAvailableAt,
                registrationExpiredAt,
                status
        );
    }

    public ShipperRegistrationVerificationState withNewOtp(
            String newOtpHash,
            Instant now
    ) {
        requirePending();

        return new ShipperRegistrationVerificationState(
                newOtpHash,
                attemptCount,
                resendCount + 1,
                now.plus(REGISTER_OTP_TTL),
                now.plus(REGISTER_RESEND_COOLDOWN),
                registrationExpiredAt,
                status
        );
    }

    public ShipperRegistrationVerificationState beginVerification() {
        requirePending();

        return new ShipperRegistrationVerificationState(
                otpHash,
                attemptCount,
                resendCount,
                otpExpiredAt,
                resendAvailableAt,
                registrationExpiredAt,
                ShipperRegistrationVerificationStatus.VERIFYING
        );
    }

    public ShipperRegistrationVerificationState releaseVerificationClaim() {
        if (status != ShipperRegistrationVerificationStatus.VERIFYING) {
            throw new IllegalStateException(
                    "Registration verification is not in progress"
            );
        }

        return new ShipperRegistrationVerificationState(
                otpHash,
                attemptCount,
                resendCount,
                otpExpiredAt,
                resendAvailableAt,
                registrationExpiredAt,
                ShipperRegistrationVerificationStatus.PENDING
        );
    }

    private void requirePending() {
        if (status != ShipperRegistrationVerificationStatus.PENDING) {
            throw new IllegalStateException(
                    "Registration verification is already in progress"
            );
        }
    }
}
