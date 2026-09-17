package com.project.order_and_delivery_management.assignment.api.dto.response;

import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentCancelledBy;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentStatus;

import java.time.Instant;

public record ShipperAssignmentCancellationResponse(
        Long assignmentId,
        Long orderId,
        DeliveryAssignmentStatus status,
        Instant endedAt,
        DeliveryAssignmentCancelledBy cancelledBy,
        String cancellationReason
) {
}