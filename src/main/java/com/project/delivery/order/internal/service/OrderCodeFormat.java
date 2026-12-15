package com.project.delivery.order.internal.service;

import com.project.delivery.core.constant.BaseConstant;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

public final class OrderCodeFormat {

    static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter
                    .ofPattern(BaseConstant.ORDER_CODE_DATE_PATTERN)
                    .withResolverStyle(ResolverStyle.STRICT);

    private static final String ALPHABET = BaseConstant.ORDER_CODE_ALPHABET;
    private static final int RADIX = ALPHABET.length();
    private static final int DATE_LENGTH = 6;

    private OrderCodeFormat() {
    }

    public static boolean isValid(String orderCode) {
        if (orderCode == null
                || orderCode.length() != BaseConstant.ORDER_CODE_LENGTH
                || !orderCode.startsWith(BaseConstant.ORDER_CODE_PREFIX)) {
            return false;
        }

        String body = orderCode.substring(
                BaseConstant.ORDER_CODE_PREFIX.length()
        );

        for (int index = 0; index < body.length(); index++) {
            if (ALPHABET.indexOf(body.charAt(index)) < 0) {
                return false;
            }
        }

        if (!isValidDate(body.substring(0, DATE_LENGTH))) {
            return false;
        }

        String payload = body.substring(0, body.length() - 1);

        return checkCharacter(payload) == body.charAt(body.length() - 1);
    }

    static char checkCharacter(String payload) {
        int factor = 2;
        int sum = 0;

        for (int index = payload.length() - 1; index >= 0; index--) {
            int addend = factor * ALPHABET.indexOf(payload.charAt(index));
            sum += addend / RADIX + addend % RADIX;
            factor = factor == 2 ? 1 : 2;
        }

        return ALPHABET.charAt((RADIX - sum % RADIX) % RADIX);
    }

    private static boolean isValidDate(String datePart) {
        try {
            LocalDate.parse(datePart, DATE_FORMATTER);
            return true;
        } catch (DateTimeParseException exception) {
            return false;
        }
    }
}
