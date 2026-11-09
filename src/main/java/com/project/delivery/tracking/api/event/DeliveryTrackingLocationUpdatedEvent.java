package com.project.delivery.tracking.api.event;

import java.math.BigDecimal;
import java.time.Instant;

public record DeliveryTrackingLocationUpdatedEvent(
        Long orderId,
        Long assignmentId,
        Long customerId,
        Long receiverCustomerId,
        BigDecimal latitude,
        BigDecimal longitude,
        BigDecimal accuracyMeters,
        Instant capturedAt,
        Instant receivedAt,
        Instant expiresAt
) {
}