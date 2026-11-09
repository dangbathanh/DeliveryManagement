package com.project.delivery.payment.api.dto.response;

import com.project.delivery.core.constant.PaymentAttemptStatus;

import java.time.Instant;

public record PaymentAttemptSummaryResponse(
        Long attemptId,
        PaymentAttemptStatus attemptStatus,
        String checkoutUrl,
        Instant expiresAt,
        Instant completedAt
) {
}