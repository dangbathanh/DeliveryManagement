package com.project.delivery.customer.internal.service;

import java.util.Locale;

public interface CustomerRegistrationOtpEmailService {

    void sendRegistrationOtp(String email, String otp, Locale locale);
}
