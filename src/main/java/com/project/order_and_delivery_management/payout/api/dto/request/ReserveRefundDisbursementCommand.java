package com.project.order_and_delivery_management.payout.api.dto.request;

import java.time.Instant;

public record ReserveRefundDisbursementCommand(
        Long refundId,
        Long recipientCustomerId,
        Long amount,
        String currency,
        Instant reservedAt
) {
}