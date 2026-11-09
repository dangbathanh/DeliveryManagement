package com.project.delivery.payout.internal.model;

import com.project.delivery.core.constant.WithdrawalStatus;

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