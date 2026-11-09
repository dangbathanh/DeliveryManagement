package com.project.delivery.core.model;

public record RedisGeoSearchResult(
        String member,
        double distanceMeters
) {
}
