package com.project.order_and_delivery_management.user.api.dto.request;

import com.project.order_and_delivery_management.core.constant.ShipperOnlineStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateShipperOnlineStatusRequest(
        @NotNull
        ShipperOnlineStatus onlineStatus
) {
}