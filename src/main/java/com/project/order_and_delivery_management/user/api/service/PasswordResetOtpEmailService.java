package com.project.order_and_delivery_management.user.api.service;

public interface PasswordResetOtpEmailService {

    void sendPasswordResetOtp(
            String email,
            String otp
    );
}
