package com.project.delivery.payout.api.dto.response;

import java.time.Instant;

public record PayoutAccountResponse(
        String bankBin,
        String maskedAccountNumber,
        String accountHolderName,
        Instant createdAt,
        Instant updatedAt
) {
}