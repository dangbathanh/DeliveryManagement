package com.project.order_and_delivery_management.assignment.api.dto.response;

import com.project.order_and_delivery_management.core.constant.CodReceivableStatus;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentStatus;
import com.project.order_and_delivery_management.core.constant.OrderStatus;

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