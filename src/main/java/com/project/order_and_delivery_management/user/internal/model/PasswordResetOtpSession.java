package com.project.order_and_delivery_management.user.internal.model;

import java.time.Instant;

public record PasswordResetOtpSession(
        Long accountId,
        String email,
        String otpHash,
        int attemptCount,
        int resendCount,
        Instant otpExpiredAt,
        Instant resendAvailableAt,
        Instant sessionExpiresAt
) {

    public PasswordResetOtpSession withWrongAttempt() {
        return new PasswordResetOtpSession(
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

    public PasswordResetOtpSession withNewOtp(
            String newOtpHash,
            Instant newOtpExpiredAt,
            Instant newResendAvailableAt
    ) {
        return new PasswordResetOtpSession(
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