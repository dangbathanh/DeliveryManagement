package com.project.order_and_delivery_management.commission.api.dto.request;

import java.time.Instant;

public record HoldAssignmentCommissionCommand(
        Long assignmentId,
        Long orderId,
        Long shipperId,
        Long commissionBaseAmount,
        String currency,
        Instant heldAt
) {
}