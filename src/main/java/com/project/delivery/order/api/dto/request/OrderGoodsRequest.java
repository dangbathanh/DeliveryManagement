package com.project.delivery.order.api.dto.request;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record OrderGoodsRequest(
        @NotNull
        GoodsType type,

        @NotNull
        GoodsWeightTier weightTier,

        @NotNull
        @PositiveOrZero
        @Max(BaseConstant.ORDER_MAX_DECLARED_GOODS_VALUE_VND)
        Long declaredValue,

        @Size(max = BaseConstant.ORDER_DESCRIPTION_MAX_LENGTH)
        String description
) {
}
