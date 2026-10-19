package com.project.order_and_delivery_management.tracking.api.dto.request;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;

public record UpdateDeliveryTrackingLocationRequest(
        @NotNull
        @DecimalMin("-90")
        @DecimalMax("90")
        @Digits(integer = 2, fraction = 8)
        BigDecimal latitude,

        @NotNull
        @DecimalMin("-180")
        @DecimalMax("180")
        @Digits(integer = 3, fraction = 8)
        BigDecimal longitude,

        @DecimalMin("0")
        @DecimalMax("100")
        BigDecimal accuracyMeters,

        @NotNull
        Instant capturedAt
) {
}