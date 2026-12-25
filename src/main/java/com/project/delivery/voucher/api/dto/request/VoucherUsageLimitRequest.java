package com.project.delivery.voucher.api.dto.request;

import com.project.delivery.core.constant.BaseConstant;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record VoucherUsageLimitRequest(
        @NotNull
        @Positive
        @Max(BaseConstant.VOUCHER_MAX_TOTAL_USAGE)
        Long total,

        @NotNull
        @Positive
        @Max(BaseConstant.VOUCHER_MAX_PER_CUSTOMER_USAGE)
        Integer perCustomer
) {
}
