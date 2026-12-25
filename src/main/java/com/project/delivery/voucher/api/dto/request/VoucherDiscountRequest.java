package com.project.delivery.voucher.api.dto.request;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.VoucherDiscountType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record VoucherDiscountRequest(
        @NotNull
        VoucherDiscountType type,

        @NotNull
        @Positive
        @Max(BaseConstant.VOUCHER_MAX_AMOUNT_VND)
        Long value,

        @Positive
        @Max(BaseConstant.VOUCHER_MAX_AMOUNT_VND)
        Long maxAmount
) {
}
