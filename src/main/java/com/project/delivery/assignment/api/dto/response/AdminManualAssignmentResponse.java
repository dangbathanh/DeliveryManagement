package com.project.delivery.assignment.api.dto.response;

import com.project.delivery.core.constant.DeliveryAssignmentStatus;

import java.time.Instant;

public record AdminManualAssignmentResponse(
        Long orderId,
        Long assignmentId,
        Long shipperId,
        DeliveryAssignmentStatus status,
        Instant assignedAt,
        boolean changed
) {
}