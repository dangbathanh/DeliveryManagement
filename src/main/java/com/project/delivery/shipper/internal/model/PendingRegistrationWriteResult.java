package com.project.delivery.shipper.internal.model;

import java.util.Objects;

public record PendingRegistrationWriteResult(
        ShipperPendingRegistration pending,
        boolean created,
        String rawOtp
) {

    public PendingRegistrationWriteResult {
        Objects.requireNonNull(
                pending,
                "Shipper pending registration must not be null"
        );

        if (created && (rawOtp == null || rawOtp.isBlank())) {
            throw new IllegalArgumentException(
                    "Created shipper registration requires a raw OTP"
            );
        }

        if (!created && rawOtp != null) {
            throw new IllegalArgumentException(
                    "Updated shipper registration must not contain a raw OTP"
            );
        }
    }

    public static PendingRegistrationWriteResult created(
            ShipperPendingRegistration pending,
            String rawOtp
    ) {
        return new PendingRegistrationWriteResult(
                pending,
                true,
                rawOtp
        );
    }

    public static PendingRegistrationWriteResult updated(
            ShipperPendingRegistration pending
    ) {
        return new PendingRegistrationWriteResult(
                pending,
                false,
                null
        );
    }
}
