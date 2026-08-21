package com.project.order_and_delivery_management.location.internal.model;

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