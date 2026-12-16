package com.project.delivery.order.api.dto.request;

import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;
import com.project.delivery.core.constant.ShippingFeePayer;
import com.project.delivery.core.constant.ShippingFeePaymentMethod;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CreateCustomerOrderRequest(
        @NotNull
        @Valid
        OrderAddressRequest from,

        @NotNull
        @Valid
        OrderAddressRequest to,

        @NotNull
        DeliveryServiceType serviceType,

        @NotNull
        GoodsType goodsType,

        @NotNull
        GoodsWeightTier goodsWeightTier,

        @NotNull
        @PositiveOrZero
        @Max(BaseConstant.ORDER_MAX_DECLARED_GOODS_VALUE_VND)
        Long declaredGoodsValue,

        @NotNull
        @PositiveOrZero
        @Max(BaseConstant.ORDER_MAX_GOODS_COLLECTION_AMOUNT_VND)
        Long goodsCollectionAmount,

        @NotNull
        ShippingFeePayer shippingFeePayer,

        @NotNull
        ShippingFeePaymentMethod shippingFeePaymentMethod,

        @Min(1)
        @Schema(defaultValue = "1")
        Integer packageQuantity,

        @Size(max = BaseConstant.ORDER_DESCRIPTION_MAX_LENGTH)
        String goodsDescription,

        @Size(max = BaseConstant.ORDER_TEXT_MAX_LENGTH)
        String notes,

        @Size(max = BaseConstant.VOUCHER_CODE_MAX_LENGTH)
        @Pattern(regexp = "[A-Za-z0-9_-]+")
        String voucherCode
) {
}