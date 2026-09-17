package com.project.order_and_delivery_management.user.api.service;

import com.project.order_and_delivery_management.user.api.dto.response.ShipperPublicSummary;

import java.util.Map;
import java.util.Set;

public interface ShipperPublicQueryService {

    Map<Long, ShipperPublicSummary> getPublicSummaries(
            Set<Long> shipperIds
    );
}