package com.project.order_and_delivery_management.payout.internal.model;

public record WithdrawalReconciliationTarget(
        Long withdrawalId,
        String providerPayoutId,
        PayosPayoutSubmission submission
) {
}