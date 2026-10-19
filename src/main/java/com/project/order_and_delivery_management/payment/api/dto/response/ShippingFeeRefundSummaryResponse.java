package com.project.order_and_delivery_management.payment.api.dto.response;

import com.project.order_and_delivery_management.core.constant.RefundStatus;

import java.time.Instant;

public record ShippingFeeRefundSummaryResponse(
        Long refundId,
        RefundStatus status,
        Long amount,
        String currency,
        Instant requestedAt,
        Instant processingAt,
        Instant completedAt,
        Instant manualReviewAt
) {
}