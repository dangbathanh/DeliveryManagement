package com.project.delivery.order.api.dto.request;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.DeliveryServiceType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CreateCustomerOrderRequest(
        @NotNull
        DeliveryServiceType serviceType,

        @NotNull
        @Valid
        OrderAddressRequest from,

        @NotNull
        @Valid
        OrderAddressRequest to,

        @NotNull
        @Valid
        OrderGoodsRequest goods,

        @NotNull
        @PositiveOrZero
        @Max(BaseConstant.ORDER_MAX_GOODS_COLLECTION_AMOUNT_VND)
        Long goodsCollectionAmount,

        @NotNull
        @Valid
        OrderShippingFeeRequest shippingFee,

        @Size(max = BaseConstant.VOUCHER_CODE_MAX_LENGTH)
        @Pattern(regexp = "[A-Za-z0-9_-]+")
        String voucherCode,

        @Size(max = BaseConstant.ORDER_TEXT_MAX_LENGTH)
        String notes
) {
}
