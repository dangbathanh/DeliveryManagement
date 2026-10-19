package com.project.order_and_delivery_management.payout.internal.model;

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