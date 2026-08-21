package com.project.order_and_delivery_management.payment.internal.model;

import com.project.order_and_delivery_management.core.constant.PaymentAttemptStatus;
import com.project.order_and_delivery_management.core.constant.PaymentProvider;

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
        Long totalAmount,
        String currency,
        Instant expiresAt,
        boolean reused
) {
}