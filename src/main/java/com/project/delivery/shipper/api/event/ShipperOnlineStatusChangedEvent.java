package com.project.delivery.shipper.api.event;

import com.project.delivery.shipper.api.model.ShipperOnlineStatus;

public record ShipperOnlineStatusChangedEvent(
        Long shipperId,
        ShipperOnlineStatus onlineStatus
) {
}