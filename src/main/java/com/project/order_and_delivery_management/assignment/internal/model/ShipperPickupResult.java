package com.project.order_and_delivery_management.assignment.internal.model;

import com.project.order_and_delivery_management.assignment.api.dto.response.ShipperPickupResponse;

public record ShipperPickupResult(
        ShipperPickupResponse response,
        boolean newlyPickedUp
) {
}