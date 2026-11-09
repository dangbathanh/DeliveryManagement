package com.project.delivery.cod.api.dto.response;

import java.time.Instant;

public record CodAdvanceSnapshot(
        Long advanceId,
        Long orderId,
        Long assignmentId,
        Long shipperId,
        long amount,
        String currency,
        Instant advancedAt
) {
}