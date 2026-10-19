package com.project.order_and_delivery_management.payment.internal.model;

import com.project.order_and_delivery_management.core.constant.PaymentAttemptStatus;
import com.project.order_and_delivery_management.core.constant.PaymentProvider;
import com.project.order_and_delivery_management.core.constant.WalletTopUpStatus;

import java.time.Instant;

public record WalletTopUpAttemptReservation(
        Long topUpId,
        Long shipperId,
        WalletTopUpStatus topUpStatus,
        Long attemptId,
        PaymentProvider provider,
        PaymentAttemptStatus attemptStatus,
        String providerPaymentLinkId,
        String checkoutUrl,
        Long amount,
        String currency,
        Instant paidAt,
        Instant expiresAt,
        boolean reused
) {
}