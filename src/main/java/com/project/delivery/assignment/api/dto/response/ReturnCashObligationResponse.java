package com.project.delivery.assignment.api.dto.response;

public record ReturnCashObligationResponse(
        long advanceRecoveryAmount,
        long outboundShippingFeeAmount,
        long returnFeeAmount,
        long totalAmount
) {
}
