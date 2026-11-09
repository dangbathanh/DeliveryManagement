package com.project.delivery.commission.api.dto.request;

import java.time.Instant;

public record SettleAssignmentCommissionCommand(
        Long assignmentId,
        Long orderId,
        Long shipperId,
        Instant occurredAt
) {
}