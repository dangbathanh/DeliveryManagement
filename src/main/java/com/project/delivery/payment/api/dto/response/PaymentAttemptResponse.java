package com.project.delivery.payment.api.dto.response;

import com.project.delivery.core.constant.PaymentAttemptStatus;

import java.time.Instant;

public record PaymentAttemptResponse(
        Long orderId,
        String orderCode,
        Long paymentId,
        Long attemptId,
        PaymentAttemptStatus attemptStatus,
        String checkoutUrl,
        Long shippingFeeAmount,
        String currency,
        Instant expiresAt,
        boolean reused
) {
}