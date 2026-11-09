package com.project.delivery.shipper.internal.service;

import java.util.Locale;

public interface ShipperRegistrationOtpEmailService {

    void sendRegistrationOtp(
            String email,
            String otp,
            Locale locale
    );
}
