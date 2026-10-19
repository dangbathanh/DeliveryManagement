package com.project.order_and_delivery_management.tracking.api.dto.response;

import com.project.order_and_delivery_management.core.constant.DeliveryTrackingAvailability;

import java.math.BigDecimal;
import java.time.Instant;

public record DeliveryTrackingLocationResponse(
        Long orderId,
        Long assignmentId,
        DeliveryTrackingAvailability availability,
        BigDecimal latitude,
        BigDecimal longitude,
        BigDecimal accuracyMeters,
        Instant capturedAt,
        Instant receivedAt,
        Instant expiresAt
) {
}