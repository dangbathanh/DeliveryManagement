package com.project.delivery.order.api.dto.response;

import com.project.delivery.core.constant.ShippingFeePayer;
import com.project.delivery.core.constant.ShippingFeePaymentMethod;

public record OrderShippingFeeResponse(
        ShippingFeePayer payer,
        ShippingFeePaymentMethod paymentMethod,
        Long gross,
        Long discount,
        Long payable,
        Long returnFee
) {
}
