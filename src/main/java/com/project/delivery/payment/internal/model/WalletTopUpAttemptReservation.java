package com.project.delivery.payment.internal.model;

import com.project.delivery.core.constant.PaymentAttemptStatus;
import com.project.delivery.core.constant.PaymentProvider;
import com.project.delivery.core.constant.WalletTopUpStatus;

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