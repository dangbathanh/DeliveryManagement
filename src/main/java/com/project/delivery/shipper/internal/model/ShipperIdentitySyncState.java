package com.project.delivery.shipper.internal.model;

public record ShipperIdentitySyncState(
        Long shipperId,
        String keycloakUserId,
        boolean loginAllowed
) {
}
