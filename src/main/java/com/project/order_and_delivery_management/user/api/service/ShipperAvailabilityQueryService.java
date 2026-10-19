package com.project.order_and_delivery_management.user.api.service;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperAvailabilitySessionResponse;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperAvailabilitySummaryResponse;

public interface ShipperAvailabilityQueryService {

    PagedData<ShipperAvailabilitySessionResponse> getHistory(
            AuthDomain domain,
            Long shipperId,
            int page,
            int size
    );

    ShipperAvailabilitySummaryResponse getSummary(
            AuthDomain domain,
            Long shipperId
    );
}