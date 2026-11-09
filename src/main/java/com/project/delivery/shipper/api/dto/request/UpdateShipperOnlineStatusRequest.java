package com.project.delivery.shipper.api.dto.request;

import com.project.delivery.shipper.api.model.ShipperOnlineStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateShipperOnlineStatusRequest(
        @NotNull
        ShipperOnlineStatus onlineStatus
) {
}