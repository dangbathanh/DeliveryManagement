package com.project.delivery.assignment.internal.model;

import com.project.delivery.assignment.api.dto.response.ShipperPickupResponse;

public record ShipperPickupResult(
        ShipperPickupResponse response,
        boolean newlyPickedUp
) {
}