package com.project.delivery.core.util;

public final class Sha256HashFormat {

    private static final int HEX_LENGTH = 64;

    private Sha256HashFormat() {
    }

    public static boolean isValid(String value) {
        if (value == null || value.length() != HEX_LENGTH) {
            return false;
        }

        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            boolean decimalDigit = character >= '0' && character <= '9';
            boolean lowercaseHexLetter = character >= 'a' && character <= 'f';

            if (!decimalDigit && !lowercaseHexLetter) {
                return false;
            }
        }

        return true;
    }
}
