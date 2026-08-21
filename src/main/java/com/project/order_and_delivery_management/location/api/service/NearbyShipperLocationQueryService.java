package com.project.order_and_delivery_management.location.api.service;

import com.project.order_and_delivery_management.location.api.model.NearbyShipperLocation;
import com.project.order_and_delivery_management.routing.api.model.RoutePoint;

import java.util.List;

public interface NearbyShipperLocationQueryService {

    List<NearbyShipperLocation> findNearby(
            RoutePoint center,
            double radiusKilometers,
            int limit
    );
}