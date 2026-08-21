package com.project.order_and_delivery_management.user.api.dto.response;

import com.project.order_and_delivery_management.core.constant.AccountStatus;
import com.project.order_and_delivery_management.core.constant.AuthDomain;

import java.time.Instant;

public record AccountRestrictionResponse(
        Long accountId,
        AuthDomain domain,
        AccountStatus accountStatus,
        Instant restrictedAt,
        Instant suspendedUntil,
        Long restrictedByAdminId,
        String restrictionReason
) {
}