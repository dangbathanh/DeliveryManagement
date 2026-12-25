package com.project.delivery.commission.internal.service.impl;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AssignmentCommissionServiceImplTest {

    private final AssignmentCommissionServiceImpl service =
            new AssignmentCommissionServiceImpl(null, null, null);

    @ParameterizedTest
    @CsvSource({
            "30000, 6000",
            "30002, 6000",
            "30003, 6001"
    })
    void calculateCommission_roundsHalfUpToWholeDong(long baseAmount, long expected) {
        assertEquals(expected, service.calculateCommission(baseAmount));
    }
}
