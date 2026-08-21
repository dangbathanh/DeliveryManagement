package com.project.order_and_delivery_management.user.api.service;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.user.api.dto.request.SubmitShipperRegistrationFiles;
import com.project.order_and_delivery_management.user.api.dto.request.SubmitShipperRegistrationRequest;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperOnboardingStatusResponse;

public interface ShipperOnboardingService {

    ShipperOnboardingStatusResponse submit(
            AuthDomain domain,
            Long shipperId,
            SubmitShipperRegistrationRequest request,
            SubmitShipperRegistrationFiles files
    );

    ShipperOnboardingStatusResponse getStatus(AuthDomain domain, Long shipperId);
}