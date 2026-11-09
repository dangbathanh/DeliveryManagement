package com.project.delivery.shipper.api.service;

import com.project.delivery.shipper.api.dto.response.ShipperRatingStats;

public interface ShipperRatingStatsService {

    ShipperRatingStats recordRating(
            Long shipperId,
            int score
    );

    ShipperRatingStats getRatingStats(
            Long shipperId
    );
}