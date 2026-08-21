package com.project.order_and_delivery_management.core.util;

public final class TextNormalizer {

    private TextNormalizer() {
    }

    public static String trimToNull(String value) {
        if (value == null) {
            return null;
        }

        String normalized = value.trim();

        return normalized.isEmpty()
                ? null
                : normalized;
    }

    public static String trimToNullAndTruncate(
            String value,
            int maxLength
    ) {
        if (maxLength <= 0) {
            throw new IllegalArgumentException(
                    "Maximum length must be greater than zero"
            );
        }

        String normalized = trimToNull(value);

        if (normalized == null
                || normalized.length() <= maxLength) {
            return normalized;
        }

        return normalized.substring(0, maxLength);
    }
}