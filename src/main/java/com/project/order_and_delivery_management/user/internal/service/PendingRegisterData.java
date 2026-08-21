package com.project.order_and_delivery_management.user.internal.service;

import com.project.order_and_delivery_management.core.constant.RegisterRole;

import java.time.Instant;

public record PendingRegisterData(
        String email,
        String phoneNumber,
        String username,
        String password,
        RegisterRole role,
        String otp,
        int attemptCount,
        int resendCount,
        Instant otpExpiredAt,
        Instant resendAvailableAt,
        Instant registrationExpiredAt
) {
    public PendingRegisterData withWrongAttempt() {
        return new PendingRegisterData(
                email, phoneNumber, username, password, role, otp,
                attemptCount + 1, resendCount,
                otpExpiredAt, resendAvailableAt, registrationExpiredAt
        );
    }

    public PendingRegisterData withNewOtp(String newOtp, Instant otpExpiredAt, Instant resendAvailableAt) {
        return new PendingRegisterData(
                email, phoneNumber, username, password, role, newOtp,
                attemptCount, resendCount + 1,
                otpExpiredAt, resendAvailableAt, registrationExpiredAt
        );
    }
}
