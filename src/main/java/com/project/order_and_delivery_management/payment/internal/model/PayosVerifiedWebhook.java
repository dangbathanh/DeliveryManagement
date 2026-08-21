package com.project.order_and_delivery_management.payment.internal.model;

import java.time.Instant;

public record PayosVerifiedWebhook(
        Long orderCode,
        Long amount,
        String reference,
        Instant transactionTime,
        String currency,
        String paymentLinkId,
        String resultCode,
        String resultDescription
) {
}