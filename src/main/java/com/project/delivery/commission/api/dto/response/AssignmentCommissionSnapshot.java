package com.project.delivery.commission.api.dto.response;

import com.project.delivery.core.constant.AssignmentCommissionStatus;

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