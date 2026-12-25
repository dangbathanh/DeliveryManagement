package com.project.delivery.rating.api.dto.response;

import java.time.Instant;

public record ShipperReceivedRatingResponse(
        Long ratingId,
        Long assignmentId,
        Integer score,
        String comment,
        Instant ratedAt
) {
}