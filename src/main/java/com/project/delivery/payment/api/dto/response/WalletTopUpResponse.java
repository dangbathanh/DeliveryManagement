package com.project.delivery.payment.api.dto.response;

import com.project.delivery.core.constant.WalletTopUpStatus;

import java.time.Instant;

public record WalletTopUpResponse(
        Long topUpId,
        WalletTopUpStatus status,
        Long amount,
        Instant paidAt,
        PaymentAttemptSummaryResponse latestAttempt
) {
}