package com.project.delivery.shipper.internal.util;

import com.project.delivery.core.util.AccountInputNormalizer;
import com.project.delivery.core.util.Sha256HashFormat;

public final class ShipperPasswordResetRedisKeyFactory {

    private static final String PENDING_PREFIX =
            "shipper:password-reset:";
    private static final String AUTHORIZATION_PREFIX =
            "shipper:password-reset-token:";

    private ShipperPasswordResetRedisKeyFactory() {
    }

    public static String pending(String normalizedEmail) {
        validateNormalizedEmail(normalizedEmail);
        return PENDING_PREFIX + normalizedEmail;
    }

    public static String authorization(String tokenHash) {
        validateTokenHash(tokenHash);
        return AUTHORIZATION_PREFIX + tokenHash;
    }

    private static void validateNormalizedEmail(String normalizedEmail) {
        if (normalizedEmail == null || normalizedEmail.isBlank()) {
            throw new IllegalArgumentException(
                    "Normalized shipper password reset email must not be blank"
            );
        }

        if (!AccountInputNormalizer.isNormalizedEmail(normalizedEmail)) {
            throw new IllegalArgumentException(
                    "Shipper password reset email must be normalized"
            );
        }
    }

    private static void validateTokenHash(String tokenHash) {
        if (!Sha256HashFormat.isValid(tokenHash)) {
            throw new IllegalArgumentException(
                    "Shipper password reset token hash must be lowercase SHA-256 hex"
            );
        }
    }
}
