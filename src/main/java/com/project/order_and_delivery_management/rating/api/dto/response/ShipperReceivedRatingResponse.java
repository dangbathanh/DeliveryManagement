package com.project.order_and_delivery_management.rating.api.dto.response;

import java.time.Instant;

public record ShipperReceivedRatingResponse(
        Long ratingId,
        Long orderId,
        Long assignmentId,
        Integer score,
        String comment,
        Instant ratedAt
) {
}