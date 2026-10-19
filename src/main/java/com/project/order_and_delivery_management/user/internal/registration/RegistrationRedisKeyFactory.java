package com.project.order_and_delivery_management.user.internal.registration;

import com.project.order_and_delivery_management.core.constant.AuthDomain;

import java.util.Locale;

public final class RegistrationRedisKeyFactory {

    private static final String REGISTRATION_PREFIX =
            "registration:";

    private RegistrationRedisKeyFactory() {
    }

    public static String pending(
            AuthDomain accountType,
            String normalizedEmail
    ) {
        if (accountType == null) {
            throw new IllegalArgumentException(
                    "Registration account type must not be null"
            );
        }

        validateNormalizedEmail(normalizedEmail);

        String accountTypeSegment = switch (accountType) {
            case CUSTOMER -> "customer";
            case SHIPPER -> "shipper";
            case ADMIN -> throw new IllegalArgumentException(
                    "Admin registration is not supported"
            );
        };

        return REGISTRATION_PREFIX
                + accountTypeSegment
                + ":"
                + normalizedEmail;
    }

    private static void validateNormalizedEmail(
            String normalizedEmail
    ) {
        if (normalizedEmail == null
                || normalizedEmail.isBlank()) {
            throw new IllegalArgumentException(
                    "Normalized registration email must not be blank"
            );
        }

        String expected = normalizedEmail.strip()
                .toLowerCase(Locale.ROOT);

        if (!normalizedEmail.equals(expected)) {
            throw new IllegalArgumentException(
                    "Registration email must be normalized"
            );
        }
    }
}