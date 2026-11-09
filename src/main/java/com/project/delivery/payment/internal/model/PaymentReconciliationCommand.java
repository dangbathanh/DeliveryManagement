package com.project.delivery.payment.internal.model;

import java.time.Instant;

public record PaymentReconciliationCommand(
        PaymentReconciliationAction action,
        String providerPaymentLinkId,
        String checkoutUrl,
        String providerStatus,
        String providerTransactionId,
        Instant paidAt,
        String providerMessage
) {
}
