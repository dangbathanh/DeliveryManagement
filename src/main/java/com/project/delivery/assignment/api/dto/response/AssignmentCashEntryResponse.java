package com.project.delivery.assignment.api.dto.response;

import com.project.delivery.core.constant.AssignmentCashEntryType;

import java.time.Instant;

public record AssignmentCashEntryResponse(
        AssignmentCashEntryType type,
        long amount,
        Instant recordedAt
) {
}
