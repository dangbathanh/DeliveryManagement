package com.project.delivery.order.api.dto.request;

import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;
import jakarta.validation.constraints.NotNull;

public record EstimateOrderGoodsRequest(
        @NotNull
        GoodsType type,

        @NotNull
        GoodsWeightTier weightTier
) {
}
