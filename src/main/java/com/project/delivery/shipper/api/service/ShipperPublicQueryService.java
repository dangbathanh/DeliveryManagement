package com.project.delivery.shipper.api.service;

import com.project.delivery.shipper.api.dto.response.ShipperPublicSummary;

import java.util.Map;
import java.util.Set;

public interface ShipperPublicQueryService {

    Map<Long, ShipperPublicSummary> getPublicSummaries(
            Set<Long> shipperIds
    );
}