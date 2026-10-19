package com.project.order_and_delivery_management.assignment.api.dto.response;

import java.time.Instant;

public record CompletedAssignmentSnapshot(
        Long assignmentId,
        Long orderId,
        Long shipperId,
        Instant completedAt
) {
}