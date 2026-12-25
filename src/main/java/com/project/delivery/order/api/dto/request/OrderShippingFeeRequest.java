package com.project.delivery.order.api.dto.request;

import com.project.delivery.core.constant.ShippingFeePayer;
import com.project.delivery.core.constant.ShippingFeePaymentMethod;
import jakarta.validation.constraints.NotNull;

public record OrderShippingFeeRequest(
        @NotNull
        ShippingFeePayer payer,

        @NotNull
        ShippingFeePaymentMethod paymentMethod
) {
}
