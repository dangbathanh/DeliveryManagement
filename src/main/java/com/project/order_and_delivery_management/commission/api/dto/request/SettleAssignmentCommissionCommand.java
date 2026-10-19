package com.project.order_and_delivery_management.commission.api.dto.request;

import java.time.Instant;

public record SettleAssignmentCommissionCommand(
        Long assignmentId,
        Long orderId,
        Long shipperId,
        Instant occurredAt
) {
}