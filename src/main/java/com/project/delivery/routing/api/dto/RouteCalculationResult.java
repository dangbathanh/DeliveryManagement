package com.project.delivery.routing.api.dto;

public record RouteCalculationResult(
        long distanceMeters,
        long durationSeconds
) {
}
