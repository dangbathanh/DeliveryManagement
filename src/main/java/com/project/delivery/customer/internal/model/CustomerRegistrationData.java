package com.project.delivery.customer.internal.model;

public record CustomerRegistrationData(
        String phoneNumber,
        String username,
        String passwordHash
) {

    public CustomerRegistrationData {
        requireText(phoneNumber, "Customer registration phone number");
        requireText(username, "Customer registration username");
        requireText(passwordHash, "Customer registration password hash");
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    field + " must not be blank"
            );
        }
    }
}
