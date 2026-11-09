package com.project.delivery.shipper.internal.model;

import com.project.delivery.shipper.api.model.ShipperAccessStatus;

public record CreatedShipperAccount(
        Long shipperId,
        ShipperAccessStatus accessStatus
) {
}