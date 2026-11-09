package com.project.delivery.payout.internal.model;

import com.project.delivery.core.constant.RefundProvider;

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