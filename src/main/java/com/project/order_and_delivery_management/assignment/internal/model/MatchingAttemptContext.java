package com.project.order_and_delivery_management.assignment.internal.model;

import java.math.BigDecimal;
import java.time.Instant;

public record MatchingAttemptContext(
        Long matchingId,
        Long orderId,
        String orderCode,
        BigDecimal pickupLatitude,
        BigDecimal pickupLongitude,
        Instant searchStartedAt,
        Instant searchDeadlineAt
) {
}