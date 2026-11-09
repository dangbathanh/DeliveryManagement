package com.project.delivery.order.api.dto.response;

import com.project.delivery.core.constant.RouteScope;
import com.project.delivery.core.constant.ShippingFeePayer;

public record CustomerOrderPricingPreviewResponse(
        RouteScope routeScope,
        long distanceMeters,
        long routeDurationSeconds,
        Long pricingRateCardId,
        String pricingRateCardCode,
        long pricingRateCardVersion,
        String currency,
        long grossShippingFee,
        long returnFeeAmount,
        int returnFeeRatePercent,
        ShippingFeePayer returnFeePayer
) {
}
