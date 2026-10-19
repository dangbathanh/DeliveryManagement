package com.project.order_and_delivery_management.payout.internal.model;

import com.project.order_and_delivery_management.core.constant.WithdrawalStatus;

import java.time.Instant;

public record WithdrawalReservationResult(
        Long withdrawalId,
        Long shipperId,
        Long amount,
        String currency,
        WithdrawalStatus status,
        String providerReference,
        Instant reservedAt,
        boolean replayed
) {
}