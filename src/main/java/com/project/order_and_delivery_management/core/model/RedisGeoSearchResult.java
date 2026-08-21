package com.project.order_and_delivery_management.core.model;

public record RedisGeoSearchResult(
        String member,
        double distanceMeters
) {
}
