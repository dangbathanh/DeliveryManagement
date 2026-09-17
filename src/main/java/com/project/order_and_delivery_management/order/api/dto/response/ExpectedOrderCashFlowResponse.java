package com.project.order_and_delivery_management.order.api.dto.response;

public record ExpectedOrderCashFlowResponse(
        Long expectedAdvanceAmount,
        Long expectedSenderCollectionAmount,
        Long expectedReceiverCollectionAmount,
        Long expectedShipperShippingFeeAmount,
        Long expectedPlatformShippingSubsidyAmount
) {
}