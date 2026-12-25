package com.project.delivery.customer.internal.service;

import java.util.Locale;

public interface CustomerPasswordResetOtpEmailService {

    void sendPasswordResetOtp(
            String email,
            String otp,
            Locale locale
    );
}
