package com.project.delivery.core.util;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Locale;

public final class ConstraintViolationUtils {

    private ConstraintViolationUtils() {
    }

    public static String constraintName(
            DataIntegrityViolationException exception
    ) {
        if (exception.getCause() instanceof ConstraintViolationException hibernateException) {
            return hibernateException.getConstraintName();
        }

        return null;
    }

    public static boolean isViolationOf(
            DataIntegrityViolationException exception,
            String constraintName
    ) {
        String expected = constraintName.toLowerCase(Locale.ROOT);
        String actual = constraintName(exception);

        if (actual != null) {
            return actual.toLowerCase(Locale.ROOT).contains(expected);
        }

        String message = exception.getMostSpecificCause().getMessage();

        return message != null
                && message.toLowerCase(Locale.ROOT).contains(expected);
    }
}
