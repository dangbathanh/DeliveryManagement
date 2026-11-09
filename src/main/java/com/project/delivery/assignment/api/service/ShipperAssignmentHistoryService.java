package com.project.delivery.assignment.api.service;

import com.project.delivery.assignment.api.dto.response.ShipperAssignmentHistoryDetailResponse;
import com.project.delivery.assignment.api.dto.response.ShipperAssignmentHistorySummaryResponse;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.core.model.PagedData;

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