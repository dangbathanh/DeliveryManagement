package com.project.delivery.pricing.api.dto.request;

import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;

public record ShippingPricingRequest(
        DeliveryServiceType serviceType,
        long distanceMeters,
        GoodsType goodsType,
        GoodsWeightTier weightTier
) {
}