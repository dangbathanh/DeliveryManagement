package com.project.delivery.customer.internal.model;

public record CustomerRegistrationData(
        String phoneNumber,
        String username
) {

    public CustomerRegistrationData {
        requireText(phoneNumber, "Customer registration phone number");
        requireText(username, "Customer registration username");
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    field + " must not be blank"
            );
        }
    }
}
