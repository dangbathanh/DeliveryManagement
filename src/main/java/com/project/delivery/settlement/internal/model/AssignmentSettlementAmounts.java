package com.project.delivery.settlement.internal.model;

public record AssignmentSettlementAmounts(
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
        long netEarningAmount
) {
}