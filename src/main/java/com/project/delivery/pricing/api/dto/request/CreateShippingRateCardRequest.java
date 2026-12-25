package com.project.delivery.pricing.api.dto.request;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

public record CreateShippingRateCardRequest(
        @NotNull
        DeliveryServiceType serviceType,

        @NotBlank
        @Size(max = BaseConstant.SHIPPING_RATE_CARD_NAME_MAX_LENGTH)
        String name,

        @NotNull
        @Positive
        @Max(BaseConstant.SHIPPING_MAX_DISTANCE_METERS)
        Long baseDistanceMeters,

        @NotNull
        @PositiveOrZero
        @Max(BaseConstant.SHIPPING_MAX_AMOUNT_VND)
        Long baseFee,

        @NotEmpty
        List<@NotNull @Valid DistanceTierRequest> distanceTiers,

        @NotNull
        Map<GoodsType, @NotNull @PositiveOrZero @Max(BaseConstant.SHIPPING_MAX_AMOUNT_VND) Long> goodsSurcharges,

        @NotNull
        Map<GoodsWeightTier, @NotNull @PositiveOrZero @Max(BaseConstant.SHIPPING_MAX_AMOUNT_VND) Long> weightSurcharges
) implements ShippingRateCardConfigurationRequest {
}
