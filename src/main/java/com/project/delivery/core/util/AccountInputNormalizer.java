package com.project.delivery.core.util;

import java.util.Locale;
import java.util.Objects;

public final class AccountInputNormalizer {

    private AccountInputNormalizer() {
    }

    public static String email(String value) {
        return Objects.requireNonNull(value, "Email must not be null")
                .strip()
                .toLowerCase(Locale.ROOT);
    }

    public static String phoneNumber(String value) {
        return Objects.requireNonNull(value, "Phone number must not be null")
                .strip();
    }

    public static String username(String value) {
        return Objects.requireNonNull(value, "Username must not be null")
                .strip();
    }

    public static boolean isNormalizedEmail(String value) {
        return value != null
                && !value.isBlank()
                && value.equals(email(value));
    }
}
