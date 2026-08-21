package com.project.order_and_delivery_management.payment.internal.model;

import com.project.order_and_delivery_management.payment.internal.dto.response.PayosPaymentTransactionData;

import java.util.List;

public record PayosPaymentQueryResult(
        String providerPaymentLinkId,
        String checkoutUrl,
        Long orderCode,
        Long amount,
        Long amountPaid,
        Long amountRemaining,
        String status,
        List<PayosPaymentTransactionData> transactions,
        String cancellationReason,
        String canceledAt
) {
}