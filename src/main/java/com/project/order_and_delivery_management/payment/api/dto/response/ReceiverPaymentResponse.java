package com.project.order_and_delivery_management.payment.api.dto.response;

import com.project.order_and_delivery_management.core.constant.PaymentStatus;

import java.time.Instant;

public record ReceiverPaymentResponse(
        Long orderId,
        String orderCode,
        Long paymentId,
        PaymentStatus paymentStatus,
        Long goodsAmount,
        Long shippingAmount,
        Long totalAmount,
        String currency,
        Instant paymentDueAt,
        Instant paidAt,
        PaymentAttemptSummaryResponse latestAttempt
) {
}