package com.project.delivery.payment.api.dto.request;

import com.project.delivery.core.constant.BaseConstant;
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