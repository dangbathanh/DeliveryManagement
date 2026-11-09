package com.project.delivery.shipper.internal.util;

import com.project.delivery.core.util.AccountInputNormalizer;

public final class ShipperRegistrationRedisKeyFactory {

    private static final String REGISTRATION_PREFIX =
            "registration:";

    private ShipperRegistrationRedisKeyFactory() {
    }

    public static String pending(String normalizedEmail) {
        validateNormalizedEmail(normalizedEmail);

        return REGISTRATION_PREFIX
                + "shipper"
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

        if (!AccountInputNormalizer.isNormalizedEmail(normalizedEmail)) {
            throw new IllegalArgumentException(
                    "Registration email must be normalized"
            );
        }
    }
}
