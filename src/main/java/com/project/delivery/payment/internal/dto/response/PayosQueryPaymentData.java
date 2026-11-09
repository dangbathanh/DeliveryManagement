package com.project.delivery.payment.internal.dto.response;

import java.util.List;

public record PayosQueryPaymentData(
        String id,
        Long orderCode,
        Long amount,
        Long amountPaid,
        Long amountRemaining,
        String status,
        String createdAt,
        List<PayosPaymentTransactionData> transactions,
        String cancellationReason,
        String canceledAt
) {
}