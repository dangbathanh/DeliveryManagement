package com.project.delivery.rating.api.dto.response;

import java.time.Instant;

public record ShipperRatingResponse(
        Integer score,
        String comment,
        Instant ratedAt
) {
}
