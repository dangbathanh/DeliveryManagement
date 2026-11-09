package com.project.delivery.customer.api.model;

import com.project.delivery.core.constant.AccountStatus;

import java.time.Instant;

public record CustomerRestrictionResult(
        Long customerId,
        AccountStatus accountStatus,
        Instant restrictedAt,
        Instant suspendedUntil,
        Long restrictedByAdminId,
        String restrictionReason
) {
}
