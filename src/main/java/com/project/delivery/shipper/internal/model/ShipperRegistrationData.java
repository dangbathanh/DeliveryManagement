package com.project.delivery.shipper.internal.model;

public record ShipperRegistrationData(
        String phoneNumber
) {

    public ShipperRegistrationData {
        requireText(phoneNumber, "Registration phone number");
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
