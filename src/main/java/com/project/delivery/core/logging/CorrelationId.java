package com.project.delivery.core.logging;

import org.slf4j.MDC;

import java.util.UUID;
import java.util.regex.Pattern;

public final class CorrelationId {

    public static final String MDC_KEY = "correlationId";

    private static final Pattern VALID_VALUE = Pattern.compile("[A-Za-z0-9._-]{1,128}");

    private CorrelationId() {
    }

    public static String generate() {
        return UUID.randomUUID().toString();
    }

    public static boolean isValid(String value) {
        return value != null && VALID_VALUE.matcher(value).matches();
    }

    public static void set(String value) {
        MDC.put(MDC_KEY, value);
    }

    public static String current() {
        String value = MDC.get(MDC_KEY);
        return isValid(value) ? value : null;
    }

    public static void clear() {
        MDC.remove(MDC_KEY);
    }
}
