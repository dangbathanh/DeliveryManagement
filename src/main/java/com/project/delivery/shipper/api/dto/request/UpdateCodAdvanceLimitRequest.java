package com.project.delivery.shipper.api.dto.request;

import com.project.delivery.core.constant.BaseConstant;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record UpdateCodAdvanceLimitRequest(
        @NotNull
        @PositiveOrZero
        @Max(BaseConstant.ORDER_MAX_GOODS_COLLECTION_AMOUNT_VND)
        Long amount
) {
}
