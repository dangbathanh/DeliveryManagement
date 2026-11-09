package com.project.delivery.customer.internal.model;

import java.time.Instant;

public record CustomerPasswordResetOtpSession(
        Long accountId,
        String email,
        String otpHash,
        int attemptCount,
        int resendCount,
        Instant otpExpiredAt,
        Instant resendAvailableAt,
        Instant sessionExpiresAt
) {

    public CustomerPasswordResetOtpSession withWrongAttempt() {
        return new CustomerPasswordResetOtpSession(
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

    public CustomerPasswordResetOtpSession withNewOtp(
            String newOtpHash,
            Instant newOtpExpiredAt,
            Instant newResendAvailableAt
    ) {
        return new CustomerPasswordResetOtpSession(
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
