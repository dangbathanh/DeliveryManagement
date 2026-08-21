package com.project.order_and_delivery_management.pricing.api.dto.request;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.GoodsType;
import com.project.order_and_delivery_management.core.constant.GoodsWeightTier;
import com.project.order_and_delivery_management.core.constant.RouteScope;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SaveShippingRateCardRequest(
        @NotBlank
        @Size(max = BaseConstant.SHIPPING_RATE_CARD_NAME_MAX_LENGTH)
        String name,

        @PositiveOrZero
        Long lockVersion,

        @NotNull
        @Size(min = 2, max = 2)
        List<@Valid ScopeRateRequest> scopeRates,

        @NotNull
        @Size(
                min = 5,
                max = 5
        )
        List<@Valid GoodsSurchargeRequest> goodsSurcharges,

        @NotNull
        @Size(
                min = 3,
                max = 3
        )
        List<@Valid WeightSurchargeRequest> weightSurcharges
) {

    public record ScopeRateRequest(
            @NotNull
            RouteScope routeScope,

            @NotNull
            @Positive
            @Max(BaseConstant.SHIPPING_MAX_DISTANCE_METERS)
            Long baseDistanceMeters,

            @NotNull
            @PositiveOrZero
            @Max(BaseConstant.SHIPPING_MAX_AMOUNT_VND)
            Long baseFee,

            @NotNull
            List<@Valid DistanceTierRequest> distanceTiers
    ) {
    }

    public record DistanceTierRequest(
            @NotNull
            @PositiveOrZero
            @Max(BaseConstant.SHIPPING_MAX_DISTANCE_METERS)
            Long fromDistanceMeters,

            @Positive
            @Max(BaseConstant.SHIPPING_MAX_DISTANCE_METERS)
            Long toDistanceMeters,

            @NotNull
            @PositiveOrZero
            @Max(BaseConstant.SHIPPING_MAX_AMOUNT_VND)
            Long feePerStartedKilometer
    ) {
    }

    public record GoodsSurchargeRequest(
            @NotNull
            GoodsType goodsType,

            @NotNull
            @PositiveOrZero
            @Max(BaseConstant.SHIPPING_MAX_AMOUNT_VND)
            Long amount
    ) {
    }

    public record WeightSurchargeRequest(
            @NotNull
            GoodsWeightTier weightTier,

            @PositiveOrZero
            @Max(BaseConstant.SHIPPING_MAX_AMOUNT_VND)
            @NotNull
            Long amount
    ) {
    }
}