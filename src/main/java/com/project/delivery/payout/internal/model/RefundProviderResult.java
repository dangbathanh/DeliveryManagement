package com.project.delivery.payout.internal.model;

public record RefundProviderResult(
        RefundProviderResultAction action,
        String providerPayoutId,
        String providerTransactionId,
        String providerReference,
        String approvalState,
        String transactionState,
        String accountName,
        String manualReviewReason
) {
}