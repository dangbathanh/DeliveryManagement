package com.project.delivery.core.logging;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SensitiveDataMaskerTest {

    @Test
    void maskText_masksEveryEmail() {
        assertEquals(
                "from a***@example.com to b***@mail.example.vn",
                SensitiveDataMasker.maskText("from alice@example.com to bob.tran+test@mail.example.vn")
        );
    }

    @Test
    void maskText_masksDuplicateEntryValue() {
        assertEquals(
                "Duplicate entry '***' for key 'uk_license_number'",
                SensitiveDataMasker.maskText("Duplicate entry '079123456789' for key 'uk_license_number'")
        );
    }

    @Test
    void maskText_masksDuplicateEntryValueContainingQuote() {
        assertEquals(
                "Duplicate entry '***' for key 'uk_name'",
                SensitiveDataMasker.maskText("Duplicate entry 'O'Brien' for key 'uk_name'")
        );
    }

    @Test
    void maskText_keepsOrdinaryText() {
        String text = "Delivery offer created orderId=42 shipperId=7 class=java.lang.Object@1b6d3586";

        assertEquals(text, SensitiveDataMasker.maskText(text));
    }

    @Test
    void maskText_keepsNullAndEmpty() {
        assertNull(SensitiveDataMasker.maskText(null));
        assertEquals("", SensitiveDataMasker.maskText(""));
    }
}
