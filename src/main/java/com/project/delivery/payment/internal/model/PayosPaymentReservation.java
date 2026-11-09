package com.project.delivery.payment.internal.model;

import com.project.delivery.core.constant.PaymentProvider;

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