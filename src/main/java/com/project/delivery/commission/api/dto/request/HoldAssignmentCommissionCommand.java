package com.project.delivery.commission.api.dto.request;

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