package com.project.order_and_delivery_management.payout.internal.model;

import com.project.order_and_delivery_management.core.constant.RefundProvider;

public record RefundProviderSubmission(
        Long disbursementId,
        Long refundId,
        RefundProvider provider,
        String providerReference,
        String providerIdempotencyKey,
        Long amount,
        String currency,
        String bankBin,
        String accountNumber
) {
}