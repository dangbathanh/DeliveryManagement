package com.project.order_and_delivery_management.routing.api.dto.response;

import java.util.List;

public record GoogleComputeRoutesResponse(
        List<Route> routes
) {

    public record Route(
            Long distanceMeters,
            String duration
    ) {
    }
}