package com.project.delivery.rating.api.service;

import com.project.delivery.rating.api.dto.request.CreateShipperRatingRequest;
import com.project.delivery.rating.api.dto.response.ShipperRatingResponse;

public interface ShipperRatingService {

    ShipperRatingResponse rateShipper(
            Long customerId,
            Long orderId,
            CreateShipperRatingRequest request
    );

    ShipperRatingResponse getOrderRating(
            Long customerId,
            Long orderId
    );
}