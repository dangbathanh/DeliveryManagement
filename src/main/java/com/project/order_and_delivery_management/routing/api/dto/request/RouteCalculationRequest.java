package com.project.order_and_delivery_management.routing.api.dto.request;

import com.project.order_and_delivery_management.core.constant.RoutingTravelMode;
import com.project.order_and_delivery_management.routing.api.model.RoutePoint;

public record RouteCalculationRequest(
        RoutePoint origin,
        RoutePoint destination,
        RoutingTravelMode travelMode
) {
}