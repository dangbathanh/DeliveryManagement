package com.project.delivery.pricing.api.dto.request;

import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;

public record ShippingPricingRequest(
        long distanceMeters,
        GoodsType goodsType,
        GoodsWeightTier weightTier
) {
}