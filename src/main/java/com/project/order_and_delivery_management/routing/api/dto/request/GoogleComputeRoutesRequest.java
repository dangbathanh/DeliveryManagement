package com.project.order_and_delivery_management.routing.api.dto.request;

import java.math.BigDecimal;

public record GoogleComputeRoutesRequest(
        Waypoint origin,
        Waypoint destination,
        String travelMode
) {

    public record Waypoint(
            Location location
    ) {
    }

    public record Location(
            LatLng latLng
    ) {
    }

    public record LatLng(
            BigDecimal latitude,
            BigDecimal longitude
    ) {
    }
}