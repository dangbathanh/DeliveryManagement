package com.project.order_and_delivery_management.payment.api.dto.response;

import com.project.order_and_delivery_management.core.constant.PaymentAttemptStatus;

import java.time.Instant;

public record PaymentAttemptSummaryResponse(
        Long attemptId,
        PaymentAttemptStatus attemptStatus,
        String checkoutUrl,
        Instant expiresAt,
        Instant completedAt
) {
}