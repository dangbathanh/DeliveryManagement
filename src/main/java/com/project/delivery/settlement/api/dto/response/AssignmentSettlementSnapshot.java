package com.project.delivery.settlement.api.dto.response;

import com.project.delivery.core.constant.OrderOutcomeType;

import java.time.Instant;

public record AssignmentSettlementSnapshot(
        Long settlementId,
        Long assignmentId,
        Long orderId,
        Long shipperId,
        OrderOutcomeType outcome,
        long outboundEarningAmount,
        long returnEarningAmount,
        long grossEarningAmount,
        long cashShippingFeeAmount,
        long cashReturnFeeAmount,
        long onlineShippingFeeAmount,
        long voucherSubsidyAmount,
        long walletCreditAmount,
        long outboundCommissionAmount,
        long returnCommissionAmount,
        long netEarningAmount,
        String currency,
        Instant settledAt
) {
}