package com.project.delivery.core.logging;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SensitiveDataMasker {

    private static final Pattern EMAIL = Pattern.compile(
            "[A-Za-z0-9._%+-]{1,64}@[A-Za-z0-9-]{1,63}(?:\\.[A-Za-z0-9-]{1,63})+"
    );

    private static final Pattern DUPLICATE_ENTRY = Pattern.compile(
            "Duplicate entry '.*?' for key",
            Pattern.DOTALL
    );

    private SensitiveDataMasker() {
    }

    public static String maskEmail(String email) {
        if (email == null || email.isBlank()) {
            return "unknown";
        }

        int atIndex = email.indexOf('@');

        if (atIndex <= 0) {
            return "***";
        }

        return email.charAt(0)
                + "***"
                + email.substring(atIndex);
    }

    public static String maskText(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }

        String masked = DUPLICATE_ENTRY.matcher(text)
                .replaceAll("Duplicate entry '***' for key");

        return EMAIL.matcher(masked)
                .replaceAll(match -> Matcher.quoteReplacement(maskEmail(match.group())));
    }
}
