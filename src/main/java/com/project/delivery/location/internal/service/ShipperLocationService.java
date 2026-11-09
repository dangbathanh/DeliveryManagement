package com.project.delivery.location.internal.service;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.location.api.dto.request.UpdateShipperLocationRequest;
import com.project.delivery.location.api.dto.response.ShipperLocationResponse;

public interface ShipperLocationService {

    ShipperLocationResponse updateLocation(
            AccountType domain,
            Long shipperId,
            UpdateShipperLocationRequest request
    );

    void removeCandidateLocation(Long shipperId);
}