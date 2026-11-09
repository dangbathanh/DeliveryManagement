package com.project.delivery.shipper.internal.model;

import java.util.Objects;

public record RegistrationOtpRotationResult(
        ShipperPendingRegistration pending,
        String rawOtp
) {

    public RegistrationOtpRotationResult {
        Objects.requireNonNull(
                pending,
                "Shipper pending registration must not be null"
        );

        if (rawOtp == null || rawOtp.isBlank()) {
            throw new IllegalArgumentException(
                    "Shipper registration OTP rotation requires a raw OTP"
            );
        }
    }
}
