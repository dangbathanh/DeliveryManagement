package com.project.order_and_delivery_management.payout.internal.dto.response;

import java.time.Instant;
import java.util.List;

public record PayosPayoutData(
        String id,
        String referenceId,
        List<PayosPayoutTransactionData> transactions,
        List<String> category,
        String approvalState,
        Instant createdAt
) {
}