package com.project.delivery.voucher.api.dto.request;

import com.project.delivery.core.constant.BaseConstant;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record UpdateVoucherRequest(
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
        @Valid
        VoucherDiscountRequest discount,

        @NotNull
        @PositiveOrZero
        @Max(BaseConstant.VOUCHER_MAX_AMOUNT_VND)
        Long minimumShippingFee,

        @NotNull
        @Valid
        VoucherUsageLimitRequest usageLimit,

        @NotNull
        Instant startsAt,

        @NotNull
        Instant endsAt,

        @NotNull
        @PositiveOrZero
        Long lockVersion
) implements VoucherDefinitionRequest {
}
