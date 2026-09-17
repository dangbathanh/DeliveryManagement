package com.project.order_and_delivery_management.order.api.dto.request;

import com.project.order_and_delivery_management.core.constant.GoodsType;
import com.project.order_and_delivery_management.core.constant.GoodsWeightTier;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record PreviewCustomerOrderPricingRequest(
        @NotNull
        @Positive
        Long pickupAddressId,

        @NotNull
        GoodsType goodsType,

        @NotNull
        GoodsWeightTier goodsWeightTier,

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
        BigDecimal deliveryLongitude
) {
}
