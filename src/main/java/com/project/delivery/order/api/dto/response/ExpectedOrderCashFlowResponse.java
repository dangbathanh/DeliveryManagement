package com.project.delivery.order.api.dto.response;

public record ExpectedOrderCashFlowResponse(
        Long expectedAdvanceAmount,
        Long expectedSenderCollectionAmount,
        Long expectedReceiverCollectionAmount,
        Long expectedShipperShippingFeeAmount,
        Long expectedPlatformShippingSubsidyAmount
) {
}