package com.project.order_and_delivery_management.payment.internal.model;

import com.project.order_and_delivery_management.core.constant.PaymentProvider;

import java.time.Instant;

public record PayosPaymentReservation(
        Long attemptId,
        PaymentProvider provider,
        String providerPaymentLinkId,
        Long amount,
        String currency,
        Instant expiresAt
) {
}