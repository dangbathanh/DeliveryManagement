package com.project.delivery.realtime.api.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record DeliveryTrackingRealtimeResponse(
        UUID messageId,
        Long orderId,
        Long assignmentId,
        BigDecimal latitude,
        BigDecimal longitude,
        BigDecimal accuracyMeters,
        Instant capturedAt,
        Instant receivedAt,
        Instant expiresAt
) {
}