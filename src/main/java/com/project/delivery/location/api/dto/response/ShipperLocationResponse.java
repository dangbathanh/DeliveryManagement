package com.project.delivery.location.api.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

public record ShipperLocationResponse(
        BigDecimal latitude,
        BigDecimal longitude,
        BigDecimal accuracyMeters,
        Instant updatedAt,
        Instant expiresAt
) {
}