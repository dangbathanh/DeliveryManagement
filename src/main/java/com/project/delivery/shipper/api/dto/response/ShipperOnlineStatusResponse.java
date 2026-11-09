package com.project.delivery.shipper.api.dto.response;

import com.project.delivery.shipper.api.model.ShipperOnlineStatus;

public record ShipperOnlineStatusResponse(
        ShipperOnlineStatus onlineStatus
) {
}