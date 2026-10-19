package com.project.order_and_delivery_management.payout.internal.model;

public record RefundReconciliationTarget(
        Long disbursementId,
        String providerPayoutId,
        RefundProviderSubmission submission
) {
}