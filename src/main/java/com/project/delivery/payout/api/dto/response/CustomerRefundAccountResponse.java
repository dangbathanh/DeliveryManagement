package com.project.delivery.payout.api.dto.response;

import java.time.Instant;

public record CustomerRefundAccountResponse(
        String bankBin,
        String maskedAccountNumber,
        String accountHolderName,
        Instant createdAt,
        Instant updatedAt
) {
}