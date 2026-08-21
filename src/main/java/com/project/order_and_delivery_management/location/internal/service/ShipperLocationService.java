package com.project.order_and_delivery_management.location.internal.service;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.location.api.dto.request.UpdateShipperLocationRequest;
import com.project.order_and_delivery_management.location.api.dto.response.ShipperLocationResponse;

public interface ShipperLocationService {

    ShipperLocationResponse updateLocation(
            AuthDomain domain,
            Long shipperId,
            UpdateShipperLocationRequest request
    );

    void removeCandidateLocation(Long shipperId);
}