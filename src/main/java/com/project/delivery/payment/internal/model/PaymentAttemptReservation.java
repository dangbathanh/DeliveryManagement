package com.project.delivery.payment.internal.model;

import com.project.delivery.core.constant.PaymentAttemptStatus;
import com.project.delivery.core.constant.PaymentProvider;

import java.time.Instant;

public record PaymentAttemptReservation(
        Long orderId,
        String orderCode,
        Long paymentId,
        Long attemptId,
        PaymentProvider provider,
        PaymentAttemptStatus attemptStatus,
        String providerPaymentLinkId,
        String checkoutUrl,
        Long amount,
        String currency,
        Instant expiresAt,
        boolean reused
) {
}