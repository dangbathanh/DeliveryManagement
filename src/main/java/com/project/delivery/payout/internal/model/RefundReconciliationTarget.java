package com.project.delivery.payout.internal.model;

public record RefundReconciliationTarget(
        Long disbursementId,
        String providerPayoutId,
        RefundProviderSubmission submission
) {
}