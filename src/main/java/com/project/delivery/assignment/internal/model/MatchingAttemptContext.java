package com.project.delivery.assignment.internal.model;

import java.math.BigDecimal;
import java.time.Instant;

public record MatchingAttemptContext(
        Long matchingId,
        Long orderId,
        BigDecimal pickupLatitude,
        BigDecimal pickupLongitude,
        Instant searchStartedAt
) {
}
