package com.project.order_and_delivery_management.user.api.service;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.user.api.dto.request.UpdateShipperOnlineStatusRequest;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperOnlineStatusResponse;

public interface ShipperOnlineStatusService {

    ShipperOnlineStatusResponse getOnlineStatus(AuthDomain domain, Long shipperId);

    ShipperOnlineStatusResponse updateOnlineStatus(
            AuthDomain domain,
            Long shipperId,
            UpdateShipperOnlineStatusRequest request
    );
}