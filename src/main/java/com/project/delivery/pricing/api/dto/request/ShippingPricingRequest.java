package com.project.delivery.pricing.api.dto.request;

import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;
import com.project.delivery.core.constant.RouteScope;

public record ShippingPricingRequest(
        long distanceMeters,
        RouteScope routeScope,
        GoodsType goodsType,
        GoodsWeightTier weightTier
) {
}