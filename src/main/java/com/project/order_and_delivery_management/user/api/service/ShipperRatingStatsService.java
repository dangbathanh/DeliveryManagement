package com.project.order_and_delivery_management.user.api.service;

import com.project.order_and_delivery_management.user.api.dto.response.ShipperRatingStats;

public interface ShipperRatingStatsService {

    ShipperRatingStats recordRating(
            Long shipperId,
            int score
    );

    ShipperRatingStats getRatingStats(
            Long shipperId
    );
}