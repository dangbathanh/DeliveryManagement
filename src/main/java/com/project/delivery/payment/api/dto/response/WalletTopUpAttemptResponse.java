package com.project.delivery.payment.api.dto.response;

import com.project.delivery.core.constant.PaymentAttemptStatus;
import com.project.delivery.core.constant.WalletTopUpStatus;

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