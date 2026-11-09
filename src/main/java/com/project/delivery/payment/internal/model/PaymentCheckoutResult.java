package com.project.delivery.payment.internal.model;

import java.time.Instant;

public record PaymentCheckoutResult(
        String providerPaymentLinkId,
        String checkoutUrl,
        Instant expiresAt
) {
}