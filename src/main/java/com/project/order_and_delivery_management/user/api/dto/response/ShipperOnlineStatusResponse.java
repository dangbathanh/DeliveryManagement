package com.project.order_and_delivery_management.user.api.dto.response;

import com.project.order_and_delivery_management.core.constant.ShipperOnlineStatus;

public record ShipperOnlineStatusResponse(
        ShipperOnlineStatus onlineStatus
) {
}