package com.project.delivery.assignment.api.dto.response;

import com.project.delivery.core.constant.DeliveryAssignmentCancelledBy;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;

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