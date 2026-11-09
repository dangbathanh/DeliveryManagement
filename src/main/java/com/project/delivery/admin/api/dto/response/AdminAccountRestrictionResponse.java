package com.project.delivery.admin.api.dto.response;

import com.project.delivery.core.constant.AccountStatus;
import com.project.delivery.core.constant.AccountType;

import java.time.Instant;

public record AdminAccountRestrictionResponse(
        Long accountId,
        AccountType accountType,
        AccountStatus accountStatus,
        Instant restrictedAt,
        Instant suspendedUntil,
        Long restrictedByAdminId,
        String restrictionReason
) {
}
