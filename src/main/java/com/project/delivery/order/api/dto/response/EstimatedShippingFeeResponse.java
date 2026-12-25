package com.project.delivery.order.api.dto.response;

public record EstimatedShippingFeeResponse(
        long gross,
        long discount,
        long payable,
        long returnFee
) {
}
