package com.project.delivery.assignment.api.service;

import com.project.delivery.assignment.api.dto.response.OrderMatchingView;

import java.util.Map;
import java.util.Set;

public interface CustomerMatchingService {

    void retry(
            Long orderId,
            Long customerId
    );

    Map<Long, OrderMatchingView> getMatchingViews(
            Set<Long> orderIds
    );
}