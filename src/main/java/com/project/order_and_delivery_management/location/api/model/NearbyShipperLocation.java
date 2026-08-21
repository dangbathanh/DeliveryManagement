package com.project.order_and_delivery_management.location.api.model;

import java.math.BigDecimal;
import java.time.Instant;

public record NearbyShipperLocation(
        Long shipperId,
        BigDecimal latitude,
        BigDecimal longitude,
        double distanceMeters,
        Instant locationUpdatedAt
) {
}