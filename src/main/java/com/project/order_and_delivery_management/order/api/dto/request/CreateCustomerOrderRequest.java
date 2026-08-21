package com.project.order_and_delivery_management.order.api.dto.request;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.GoodsType;
import com.project.order_and_delivery_management.core.constant.GoodsWeightTier;
import com.project.order_and_delivery_management.core.constant.OrderPaymentMethod;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.PositiveOrZero;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateCustomerOrderRequest(
        @NotNull
        @Positive
        Long pickupAddressId,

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
        OrderPaymentMethod paymentMethod,

        @Min(1)
        @Schema(defaultValue = "1")
        Integer packageQuantity,

        @Size(max = BaseConstant.ORDER_DESCRIPTION_MAX_LENGTH)
        String goodsDescription,

        @Size(max = BaseConstant.ORDER_TEXT_MAX_LENGTH)
        String notes,

        @NotBlank
        @Size(max = BaseConstant.ORDER_CONTACT_NAME_MAX_LENGTH)
        String receiverName,

        @NotBlank
        @Size(max = BaseConstant.ORDER_CONTACT_PHONE_MAX_LENGTH)
        String receiverPhone,

        @NotBlank
        @Size(max = BaseConstant.ORDER_DETAIL_ADDRESS_MAX_LENGTH)
        String deliveryDetailAddress,

        @NotBlank
        @Size(max = BaseConstant.ORDER_TEXT_MAX_LENGTH)
        String deliveryMapAddress,

        @NotBlank
        @Pattern(regexp = "\\d{2}")
        String deliveryProvinceCode,

        @NotNull
        @Digits(integer = 2, fraction = 8)
        @DecimalMin("-90.0")
        @DecimalMax("90.0")
        BigDecimal deliveryLatitude,

        @NotNull
        @Digits(integer = 3, fraction = 8)
        @DecimalMin("-180.0")
        @DecimalMax("180.0")
        BigDecimal deliveryLongitude,

        @Size(max = BaseConstant.VOUCHER_CODE_MAX_LENGTH)
        @Pattern(regexp = "[A-Za-z0-9_-]+")
        String voucherCode

) {
}
