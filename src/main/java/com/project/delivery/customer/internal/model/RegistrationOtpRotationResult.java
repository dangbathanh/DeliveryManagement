package com.project.delivery.customer.internal.model;

import java.util.Objects;

public record RegistrationOtpRotationResult(
        CustomerPendingRegistration pending,
        String rawOtp
) {

    public RegistrationOtpRotationResult {
        Objects.requireNonNull(
                pending,
                "Customer pending registration must not be null"
        );

        if (rawOtp == null || rawOtp.isBlank()) {
            throw new IllegalArgumentException(
                    "Customer registration OTP rotation requires a raw OTP"
            );
        }
    }
}
