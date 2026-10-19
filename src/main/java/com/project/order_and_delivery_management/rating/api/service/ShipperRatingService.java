package com.project.order_and_delivery_management.rating.api.service;

import com.project.order_and_delivery_management.rating.api.dto.request.CreateShipperRatingRequest;
import com.project.order_and_delivery_management.rating.api.dto.response.ShipperRatingResponse;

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