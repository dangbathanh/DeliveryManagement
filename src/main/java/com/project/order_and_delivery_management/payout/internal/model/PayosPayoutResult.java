package com.project.order_and_delivery_management.payout.internal.model;

import java.time.Instant;

public record PayosPayoutResult(
        String providerPayoutId,
        String providerTransactionId,
        String providerReference,
        String approvalState,
        String transactionState,
        String accountName,
        Instant providerCreatedAt
) {
}