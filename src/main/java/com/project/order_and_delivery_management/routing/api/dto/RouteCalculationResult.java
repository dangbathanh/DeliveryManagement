package com.project.order_and_delivery_management.routing.api.dto;

public record RouteCalculationResult(
        long distanceMeters,
        long durationSeconds
) {
}
