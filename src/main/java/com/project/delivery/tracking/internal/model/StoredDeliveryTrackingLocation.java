package com.project.delivery.tracking.internal.model;

import java.math.BigDecimal;
import java.time.Instant;

public record StoredDeliveryTrackingLocation(
        Long assignmentId,
        Long orderId,
        Long shipperId,
        BigDecimal latitude,
        BigDecimal longitude,
        BigDecimal accuracyMeters,
        Instant capturedAt,
        Instant receivedAt,
        Instant lastPublishedAt
) {
}