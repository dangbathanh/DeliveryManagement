package com.project.order_and_delivery_management.pricing.api.dto.request;

import com.project.order_and_delivery_management.core.constant.GoodsType;
import com.project.order_and_delivery_management.core.constant.GoodsWeightTier;
import com.project.order_and_delivery_management.core.constant.RouteScope;

public record ShippingPricingRequest(
        long distanceMeters,
        RouteScope routeScope,
        GoodsType goodsType,
        GoodsWeightTier weightTier
) {
}