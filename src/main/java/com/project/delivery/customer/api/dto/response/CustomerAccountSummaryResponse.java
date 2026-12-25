package com.project.delivery.customer.api.dto.response;

import com.project.delivery.core.constant.AccountStatus;

import java.time.Instant;

public record CustomerAccountSummaryResponse(
        Long id,
        String username,
        String phoneNumber,
        String email,
        AccountStatus accountStatus,
        Instant suspendedUntil,
        String restrictionReason,
        Instant createdAt
) {
}
