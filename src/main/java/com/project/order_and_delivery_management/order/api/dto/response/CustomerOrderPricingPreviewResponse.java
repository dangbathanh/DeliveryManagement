package com.project.order_and_delivery_management.order.api.dto.response;

import com.project.order_and_delivery_management.core.constant.RouteScope;
import com.project.order_and_delivery_management.core.constant.ShippingFeePayer;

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
