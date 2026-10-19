package com.project.order_and_delivery_management.rating.api.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

public record ShipperRatingResponse(
        Long ratingId,
        Long orderId,
        Long assignmentId,
        Long shipperId,
        Integer score,
        String comment,
        Instant ratedAt,
        BigDecimal shipperAverageRating,
        Integer shipperRatingCount
) {
}