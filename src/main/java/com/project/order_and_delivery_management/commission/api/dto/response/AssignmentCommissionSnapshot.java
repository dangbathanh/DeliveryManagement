package com.project.order_and_delivery_management.commission.api.dto.response;

import com.project.order_and_delivery_management.core.constant.AssignmentCommissionStatus;

import java.time.Instant;

public record AssignmentCommissionSnapshot(
        Long commissionId,
        Long assignmentId,
        Long orderId,
        Long shipperId,
        AssignmentCommissionStatus status,
        long commissionBaseAmount,
        int commissionRatePercent,
        long commissionAmount,
        String currency,
        Instant heldAt,
        Instant capturedAt,
        Instant releasedAt
) {
}