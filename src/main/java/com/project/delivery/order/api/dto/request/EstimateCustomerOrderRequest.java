package com.project.delivery.order.api.dto.request;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.DeliveryServiceType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record EstimateCustomerOrderRequest(
        @NotNull
        DeliveryServiceType serviceType,

        @NotNull
        @Valid
        OrderLocationRequest from,

        @NotNull
        @Valid
        OrderLocationRequest to,

        @NotNull
        @Valid
        EstimateOrderGoodsRequest goods,

        @Size(max = BaseConstant.VOUCHER_CODE_MAX_LENGTH)
        @Pattern(regexp = "[A-Za-z0-9_-]+")
        String voucherCode
) {
}
