package com.project.order_and_delivery_management.user.api.service;

public interface RegisterOtpEmailService {
    void sendRegisterOtp(String email, String otp);
}