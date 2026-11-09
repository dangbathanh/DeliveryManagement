package com.project.delivery.payout.internal.model;

public record WithdrawalReconciliationTarget(
        Long withdrawalId,
        String providerPayoutId,
        PayosPayoutSubmission submission
) {
}