package com.project.delivery.routing.api.dto.request;

import com.project.delivery.core.constant.RoutingTravelMode;
import com.project.delivery.routing.api.model.RoutePoint;

public record RouteCalculationRequest(
        RoutePoint origin,
        RoutePoint destination,
        RoutingTravelMode travelMode
) {
}