package com.project.delivery.order.api.dto.response;

public record CustomerOrderEstimateResponse(
        long distanceMeters,
        long durationSeconds,
        EstimatedShippingFeeResponse shippingFee,
        String voucherCode
) {
}
