package com.project.delivery.location.api.service;

import com.project.delivery.location.api.model.NearbyShipperLocation;
import com.project.delivery.routing.api.model.RoutePoint;

import java.util.List;

public interface NearbyShipperLocationQueryService {

    List<NearbyShipperLocation> findNearby(
            RoutePoint center,
            double radiusKilometers,
            int limit
    );
}