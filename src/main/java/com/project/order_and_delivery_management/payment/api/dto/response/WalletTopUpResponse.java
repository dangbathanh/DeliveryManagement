package com.project.order_and_delivery_management.payment.api.dto.response;

import com.project.order_and_delivery_management.core.constant.WalletTopUpStatus;

import java.time.Instant;

public record WalletTopUpResponse(
        Long topUpId,
        WalletTopUpStatus topUpStatus,
        Long amount,
        String currency,
        Instant paidAt,
        PaymentAttemptSummaryResponse latestAttempt
) {
}