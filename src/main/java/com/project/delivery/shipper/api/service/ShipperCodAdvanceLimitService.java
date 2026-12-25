package com.project.delivery.shipper.api.service;

import com.project.delivery.shipper.api.dto.request.UpdateCodAdvanceLimitRequest;
import com.project.delivery.shipper.api.dto.response.CodAdvanceLimitResponse;

public interface ShipperCodAdvanceLimitService {

    CodAdvanceLimitResponse getLimit(Long shipperId);

    CodAdvanceLimitResponse updateLimit(Long shipperId, UpdateCodAdvanceLimitRequest request);
}
