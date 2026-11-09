package com.project.delivery.rating.api.service;

import com.project.delivery.core.model.PagedData;
import com.project.delivery.rating.api.dto.response.ShipperReceivedRatingResponse;
import com.project.delivery.shipper.api.dto.response.ShipperRatingStats;

public interface ShipperRatingQueryService {

    ShipperRatingStats getStats(Long shipperId);

    PagedData<ShipperReceivedRatingResponse> getRatings(
            Long shipperId,
            int page,
            int size
    );
}