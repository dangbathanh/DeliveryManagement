package com.project.delivery.order.api.dto.response;

import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.core.constant.ShippingFeePayer;

public record CustomerOrderEstimateResponse(
        DeliveryServiceType serviceType,
        long distanceMeters,
        long routeDurationSeconds,
        String currency,
        long grossShippingFee,
        String voucherCode,
        long discountAmount,
        long payableShippingFee,
        long returnFeeAmount,
        int returnFeeRatePercent,
        ShippingFeePayer returnFeePayer
) {
}