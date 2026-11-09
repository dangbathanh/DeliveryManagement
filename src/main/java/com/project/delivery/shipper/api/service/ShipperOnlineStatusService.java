package com.project.delivery.shipper.api.service;

import com.project.delivery.shipper.api.dto.request.UpdateShipperOnlineStatusRequest;
import com.project.delivery.shipper.api.dto.response.ShipperOnlineStatusResponse;

public interface ShipperOnlineStatusService {

    ShipperOnlineStatusResponse getOnlineStatus(Long shipperId);

    ShipperOnlineStatusResponse updateOnlineStatus(
            Long shipperId,
            UpdateShipperOnlineStatusRequest request
    );
}