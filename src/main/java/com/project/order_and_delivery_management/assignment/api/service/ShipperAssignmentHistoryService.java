package com.project.order_and_delivery_management.assignment.api.service;

import com.project.order_and_delivery_management.assignment.api.dto.response.ShipperAssignmentHistoryDetailResponse;
import com.project.order_and_delivery_management.assignment.api.dto.response.ShipperAssignmentHistorySummaryResponse;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentStatus;
import com.project.order_and_delivery_management.core.model.PagedData;

import java.time.Instant;

public interface ShipperAssignmentHistoryService {

    PagedData<ShipperAssignmentHistorySummaryResponse> getHistory(
            Long shipperId,
            DeliveryAssignmentStatus status,
            Instant endedFrom,
            Instant endedTo,
            int page,
            int size
    );

    ShipperAssignmentHistoryDetailResponse getHistoryDetail(
            Long shipperId,
            Long assignmentId
    );
}