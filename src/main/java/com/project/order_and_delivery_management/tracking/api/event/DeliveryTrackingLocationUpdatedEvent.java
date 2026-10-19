package com.project.order_and_delivery_management.tracking.api.event;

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