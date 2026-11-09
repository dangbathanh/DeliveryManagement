package com.project.delivery.tracking.api.dto.response;

import com.project.delivery.core.constant.DeliveryTrackingAvailability;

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