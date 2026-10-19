package com.project.order_and_delivery_management.payment.api.dto.request;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CreateWalletTopUpRequest(
        @NotNull
        @Min(BaseConstant.WALLET_TOP_UP_MIN_AMOUNT_VND)
        @Max(BaseConstant.WALLET_TOP_UP_MAX_AMOUNT_VND)
        Long amount
) {
}