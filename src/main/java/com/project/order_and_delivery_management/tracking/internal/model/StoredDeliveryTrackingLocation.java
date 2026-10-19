package com.project.order_and_delivery_management.tracking.internal.model;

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