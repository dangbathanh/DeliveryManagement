package com.project.delivery.order.internal.service;

import com.project.delivery.core.constant.BaseConstant;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class OrderCodeGeneratorTest {

    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-12-14T18:30:00Z"),
            ZoneId.of(BaseConstant.DEFAULT_TIMEZONE)
    );

    private final OrderCodeGenerator generator = new OrderCodeGenerator(CLOCK);

    @Test
    void usesPrefixAndLocalDateOfConfiguredTimezone() {
        String code = generator.generate();

        assertEquals(BaseConstant.ORDER_CODE_LENGTH, code.length());
        assertTrue(code.startsWith(BaseConstant.ORDER_CODE_PREFIX + "261215"), code);
    }

    @Test
    void generatesValidAndMostlyDistinctCodes() {
        Set<String> codes = new HashSet<>();

        for (int index = 0; index < 1_000; index++) {
            String code = generator.generate();
            assertTrue(OrderCodeFormat.isValid(code), code);
            codes.add(code);
        }

        assertTrue(codes.size() > 990);
    }
}
