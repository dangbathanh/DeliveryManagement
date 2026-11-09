package com.project.delivery.shipper.api.dto.response;

import java.math.BigDecimal;

public record ShipperRatingStats(
        Long shipperId,
        BigDecimal averageRating,
        Integer ratingCount
) {
}