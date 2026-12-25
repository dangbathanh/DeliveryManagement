package com.project.delivery.pricing.api.dto.request;

import com.project.delivery.core.constant.BaseConstant;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record DistanceTierRequest(
        @Positive
        @Max(BaseConstant.SHIPPING_MAX_DISTANCE_METERS)
        Long toDistanceMeters,

        @NotNull
        @PositiveOrZero
        @Max(BaseConstant.SHIPPING_MAX_AMOUNT_VND)
        Long feePerStartedKilometer
) {
}
