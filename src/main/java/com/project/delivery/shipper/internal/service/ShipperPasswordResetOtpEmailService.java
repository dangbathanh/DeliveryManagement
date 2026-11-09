package com.project.delivery.shipper.internal.service;

import java.util.Locale;

public interface ShipperPasswordResetOtpEmailService {

    void sendPasswordResetOtp(
            String email,
            String otp,
            Locale locale
    );
}
