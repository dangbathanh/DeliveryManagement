package com.project.delivery.location.internal.model;

import java.math.BigDecimal;
import java.time.Instant;

public record ShipperLiveLocation(
        Long shipperId,
        BigDecimal latitude,
        BigDecimal longitude,
        BigDecimal accuracyMeters,
        Instant updatedAt
) {
}