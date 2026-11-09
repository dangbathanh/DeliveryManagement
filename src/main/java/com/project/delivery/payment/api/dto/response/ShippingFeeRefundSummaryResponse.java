package com.project.delivery.payment.api.dto.response;

import com.project.delivery.core.constant.RefundStatus;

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