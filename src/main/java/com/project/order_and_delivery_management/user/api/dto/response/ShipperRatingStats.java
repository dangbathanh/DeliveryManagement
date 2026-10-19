package com.project.order_and_delivery_management.user.api.dto.response;

import java.math.BigDecimal;

public record ShipperRatingStats(
        Long shipperId,
        BigDecimal averageRating,
        Integer ratingCount
) {
}