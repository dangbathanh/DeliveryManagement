package com.project.order_and_delivery_management.payment.internal.model;

import java.time.Instant;

public record PaymentCheckoutResult(
        String providerPaymentLinkId,
        String checkoutUrl,
        Instant expiresAt
) {
}