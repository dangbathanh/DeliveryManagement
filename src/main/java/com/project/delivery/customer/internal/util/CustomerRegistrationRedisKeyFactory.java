package com.project.delivery.customer.internal.util;

import com.project.delivery.core.util.AccountInputNormalizer;

public final class CustomerRegistrationRedisKeyFactory {

    private static final String CUSTOMER_REGISTRATION_PREFIX =
            "registration:customer:";

    private CustomerRegistrationRedisKeyFactory() {
    }

    public static String pending(String normalizedEmail) {
        validateNormalizedEmail(normalizedEmail);
        return CUSTOMER_REGISTRATION_PREFIX + normalizedEmail;
    }

    private static void validateNormalizedEmail(String normalizedEmail) {
        if (normalizedEmail == null || normalizedEmail.isBlank()) {
            throw new IllegalArgumentException(
                    "Normalized customer registration email must not be blank"
            );
        }

        if (!AccountInputNormalizer.isNormalizedEmail(normalizedEmail)) {
            throw new IllegalArgumentException(
                    "Customer registration email must be normalized"
            );
        }
    }
}
