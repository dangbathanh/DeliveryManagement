package com.project.order_and_delivery_management.assignment.api.dto.response;

import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentStatus;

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