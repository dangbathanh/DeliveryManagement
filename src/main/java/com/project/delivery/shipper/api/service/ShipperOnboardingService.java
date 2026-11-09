package com.project.delivery.shipper.api.service;

import com.project.delivery.shipper.api.dto.request.SubmitShipperRegistrationFiles;
import com.project.delivery.shipper.api.dto.request.SubmitShipperRegistrationRequest;
import com.project.delivery.shipper.api.dto.response.ShipperOnboardingStatusResponse;

public interface ShipperOnboardingService {

    ShipperOnboardingStatusResponse submit(
            Long shipperId,
            SubmitShipperRegistrationRequest request,
            SubmitShipperRegistrationFiles files
    );

    ShipperOnboardingStatusResponse getStatus(Long shipperId);
}