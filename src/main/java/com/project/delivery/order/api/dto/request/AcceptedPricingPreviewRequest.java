package com.project.delivery.order.api.dto.request;

import com.project.delivery.core.constant.ShippingFeePayer;
import jakarta.validation.constraints.*;

public record AcceptedPricingPreviewRequest(
        @NotNull
        @PositiveOrZero
        Long grossShippingFee,

        @NotNull
        @PositiveOrZero
        Long returnFeeAmount,

        @NotNull
        @Min(0)
        @Max(100)
        Integer returnFeeRatePercent,

        @NotNull
        ShippingFeePayer returnFeePayer,

        @NotBlank
        @Pattern(regexp = "VND")
        String currency
) {
}
