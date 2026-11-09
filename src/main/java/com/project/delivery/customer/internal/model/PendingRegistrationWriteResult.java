package com.project.delivery.customer.internal.model;

import java.util.Objects;

public record PendingRegistrationWriteResult(
        CustomerPendingRegistration pending,
        boolean created,
        String rawOtp
) {

    public PendingRegistrationWriteResult {
        Objects.requireNonNull(
                pending,
                "Customer pending registration must not be null"
        );

        if (created && (rawOtp == null || rawOtp.isBlank())) {
            throw new IllegalArgumentException(
                    "Created customer registration requires a raw OTP"
            );
        }

        if (!created && rawOtp != null) {
            throw new IllegalArgumentException(
                    "Updated customer registration must not contain a raw OTP"
            );
        }
    }

    public static PendingRegistrationWriteResult created(
            CustomerPendingRegistration pending,
            String rawOtp
    ) {
        return new PendingRegistrationWriteResult(
                pending,
                true,
                rawOtp
        );
    }

    public static PendingRegistrationWriteResult updated(
            CustomerPendingRegistration pending
    ) {
        return new PendingRegistrationWriteResult(
                pending,
                false,
                null
        );
    }
}
