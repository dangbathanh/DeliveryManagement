package com.project.order_and_delivery_management.payment.api.dto.response;

import com.project.order_and_delivery_management.core.constant.PaymentAttemptStatus;
import com.project.order_and_delivery_management.core.constant.WalletTopUpStatus;

import java.time.Instant;

public record WalletTopUpAttemptResponse(
        Long topUpId,
        WalletTopUpStatus topUpStatus,
        Long attemptId,
        PaymentAttemptStatus attemptStatus,
        String checkoutUrl,
        Long amount,
        String currency,
        Instant paidAt,
        Instant expiresAt,
        boolean reused
) {
}