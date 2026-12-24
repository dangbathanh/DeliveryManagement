package com.project.delivery.core.logging;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CorrelationIdTest {

    @AfterEach
    void clearCorrelationId() {
        CorrelationId.clear();
    }

    @Test
    void current_returnsValueSetOnThread() {
        CorrelationId.set("request-123");

        assertEquals("request-123", CorrelationId.current());
    }

    @Test
    void current_withoutValue_returnsNull() {
        assertNull(CorrelationId.current());
    }

    @Test
    void current_withValueLongerThanColumn_returnsNull() {
        CorrelationId.set("a".repeat(129));

        assertNull(CorrelationId.current());
    }
}
