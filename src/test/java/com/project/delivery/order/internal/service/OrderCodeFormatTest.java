package com.project.delivery.order.internal.service;

import com.project.delivery.core.constant.BaseConstant;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OrderCodeFormatTest {

    private static final String ALPHABET = BaseConstant.ORDER_CODE_ALPHABET;

    @Test
    void acceptsCodeWithMatchingCheckCharacter() {
        assertTrue(OrderCodeFormat.isValid(codeOf("261215ABC123")));
    }

    @Test
    void rejectsNullWrongLengthAndWrongPrefix() {
        String valid = codeOf("261215ABC123");

        assertFalse(OrderCodeFormat.isValid(null));
        assertFalse(OrderCodeFormat.isValid(""));
        assertFalse(OrderCodeFormat.isValid(valid.substring(1)));
        assertFalse(OrderCodeFormat.isValid(valid + "0"));
        assertFalse(OrderCodeFormat.isValid("SPX" + valid.substring(3)));
    }

    @Test
    void rejectsLowercaseAndCharactersOutsideAlphabet() {
        String valid = codeOf("261215ABC123");

        assertFalse(OrderCodeFormat.isValid(valid.toLowerCase()));

        for (char excluded : new char[]{'I', 'L', 'O', 'U'}) {
            String code = valid.substring(0, 12) + excluded + valid.substring(13);
            assertFalse(OrderCodeFormat.isValid(code), String.valueOf(excluded));
        }
    }

    @Test
    void rejectsImpossibleDate() {
        assertFalse(OrderCodeFormat.isValid(codeOf("261332ABC123")));
        assertFalse(OrderCodeFormat.isValid(codeOf("250229ABC123")));
        assertTrue(OrderCodeFormat.isValid(codeOf("240229ABC123")));
    }

    @Test
    void detectsEverySingleCharacterSubstitution() {
        String valid = codeOf("261215ABC123");
        int bodyStart = BaseConstant.ORDER_CODE_PREFIX.length();

        for (int position = bodyStart; position < valid.length(); position++) {
            for (char replacement : ALPHABET.toCharArray()) {
                if (replacement == valid.charAt(position)) {
                    continue;
                }

                String changed = valid.substring(0, position)
                        + replacement
                        + valid.substring(position + 1);

                assertFalse(OrderCodeFormat.isValid(changed), changed);
            }
        }
    }

    private static String codeOf(String payload) {
        return BaseConstant.ORDER_CODE_PREFIX
                + payload
                + OrderCodeFormat.checkCharacter(payload);
    }
}
