package com.project.delivery.core.logging;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScheduledJobCorrelationDecoratorTest {

    private final ScheduledJobCorrelationDecorator decorator = new ScheduledJobCorrelationDecorator();

    @AfterEach
    void clearCorrelationId() {
        CorrelationId.clear();
    }

    @Test
    void decorate_setsNewCorrelationIdForEachRunAndClearsIt() {
        List<String> correlationIds = new ArrayList<>();
        Runnable job = decorator.decorate(() -> correlationIds.add(MDC.get(CorrelationId.MDC_KEY)));

        job.run();
        assertNull(MDC.get(CorrelationId.MDC_KEY));
        job.run();
        assertNull(MDC.get(CorrelationId.MDC_KEY));

        assertTrue(CorrelationId.isValid(correlationIds.get(0)));
        assertTrue(CorrelationId.isValid(correlationIds.get(1)));
        assertNotEquals(correlationIds.get(0), correlationIds.get(1));
    }

    @Test
    void decorate_clearsCorrelationIdWhenJobFails() {
        Runnable job = decorator.decorate(() -> {
            throw new IllegalStateException("job failed");
        });

        assertThrows(IllegalStateException.class, job::run);
        assertNull(MDC.get(CorrelationId.MDC_KEY));
    }
}
