package com.project.delivery.assignment.api.dto.response;

import com.project.delivery.core.constant.CodReceivableStatus;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.core.constant.OrderStatus;

import java.time.Instant;
import java.util.List;

public record ShipperDeliveryCompletionResponse(
        Long assignmentId,
        Long orderId,
        OrderStatus orderStatus,
        DeliveryAssignmentStatus assignmentStatus,
        Instant deliveredAt,
        List<Long> proofIds,
        CodReceivableStatus receivableStatus
) {
}