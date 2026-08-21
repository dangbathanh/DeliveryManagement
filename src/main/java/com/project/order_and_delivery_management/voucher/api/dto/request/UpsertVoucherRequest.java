package com.project.order_and_delivery_management.voucher.api.dto.request;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.VoucherDiscountType;
import jakarta.validation.constraints.*;

import java.time.Instant;

public record UpsertVoucherRequest(
        @NotBlank
        @Size(max = BaseConstant.VOUCHER_CODE_MAX_LENGTH)
        @Pattern(regexp = "[A-Za-z0-9_-]+")
        String code,

        @NotBlank
        @Size(max = BaseConstant.VOUCHER_NAME_MAX_LENGTH)
        String name,

        @Size(max = BaseConstant.VOUCHER_DESCRIPTION_MAX_LENGTH)
        String description,

        @NotNull
        VoucherDiscountType discountType,

        @NotNull
        @Positive
        @Max(BaseConstant.VOUCHER_MAX_AMOUNT_VND)
        Long discountValue,

        @Positive
        @Max(BaseConstant.VOUCHER_MAX_AMOUNT_VND)
        Long maximumDiscountAmount,

        @NotNull
        @PositiveOrZero
        @Max(BaseConstant.VOUCHER_MAX_AMOUNT_VND)
        Long minimumGrossShippingFee,

        @NotNull
        @Positive
        @Max(BaseConstant.VOUCHER_MAX_TOTAL_USAGE)
        Long totalUsageLimit,

        @NotNull
        @Positive
        @Max(BaseConstant.VOUCHER_MAX_PER_CUSTOMER_USAGE)
        Integer perCustomerUsageLimit,

        @NotNull
        Instant startsAt,

        @NotNull
        Instant endsAt,

        @PositiveOrZero
        Long lockVersion
) {
}