package com.project.delivery.order.api.dto.response;

import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;

public record OrderGoodsResponse(
        GoodsType type,
        GoodsWeightTier weightTier,
        Long declaredValue,
        String description
) {
}
