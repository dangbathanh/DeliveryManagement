package com.project.order_and_delivery_management.rating.api.service;

import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.rating.api.dto.response.ShipperReceivedRatingResponse;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperRatingStats;

public interface ShipperRatingQueryService {

    ShipperRatingStats getStats(Long shipperId);

    PagedData<ShipperReceivedRatingResponse> getRatings(
            Long shipperId,
            int page,
            int size
    );
}