package com.project.order_and_delivery_management.user.api.event;

import com.project.order_and_delivery_management.core.constant.ShipperOnlineStatus;

public record ShipperOnlineStatusChangedEvent(
        Long shipperId,
        ShipperOnlineStatus onlineStatus
) {
}