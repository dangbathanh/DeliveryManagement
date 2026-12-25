package com.project.delivery.shipper.internal.model;

import java.time.Instant;

public record ShipperPasswordResetOtpSession(
        Long accountId,
        String email,
        String otpHash,
        int attemptCount,
        int resendCount,
        Instant otpExpiredAt,
        Instant resendAvailableAt,
        Instant sessionExpiresAt
) {

    public ShipperPasswordResetOtpSession withWrongAttempt() {
        return new ShipperPasswordResetOtpSession(
                accountId,
                email,
                otpHash,
                attemptCount + 1,
                resendCount,
                otpExpiredAt,
                resendAvailableAt,
                sessionExpiresAt
        );
    }

    public ShipperPasswordResetOtpSession withNewOtp(
            String newOtpHash,
            Instant newOtpExpiredAt,
            Instant newResendAvailableAt
    ) {
        return new ShipperPasswordResetOtpSession(
                accountId,
                email,
                newOtpHash,
                attemptCount,
                resendCount + 1,
                newOtpExpiredAt,
                newResendAvailableAt,
                sessionExpiresAt
        );
    }
}
