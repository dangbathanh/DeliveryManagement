package com.project.delivery.shipper.internal.model;

public record ShipperRegistrationData(
        String phoneNumber,
        String passwordHash
) {

    public ShipperRegistrationData {
        requireText(phoneNumber, "Registration phone number");
        requireText(passwordHash, "Registration password hash");
    }

    private static void requireText(
            String value,
            String field
    ) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    field + " must not be blank"
            );
        }
    }
}
