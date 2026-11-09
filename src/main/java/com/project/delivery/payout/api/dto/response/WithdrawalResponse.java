package com.project.delivery.payout.api.dto.response;

import com.project.delivery.core.constant.WithdrawalStatus;

import java.time.Instant;

public record WithdrawalResponse(
        Long id,
        WithdrawalStatus status,
        Long amount,
        String currency,
        String bankBin,
        String maskedAccountNumber,
        String accountHolderName,
        Instant reservedAt,
        Instant submittedAt,
        Instant completedAt,
        Instant createdAt
) {
}