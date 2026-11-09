package com.project.delivery.shipper.api.service;

import com.project.delivery.core.model.PagedData;
import com.project.delivery.shipper.api.dto.response.ShipperAvailabilitySessionResponse;
import com.project.delivery.shipper.api.dto.response.ShipperAvailabilitySummaryResponse;

public interface ShipperAvailabilityQueryService {

    PagedData<ShipperAvailabilitySessionResponse> getHistory(
            Long shipperId,
            int page,
            int size
    );

    ShipperAvailabilitySummaryResponse getSummary(Long shipperId);
}