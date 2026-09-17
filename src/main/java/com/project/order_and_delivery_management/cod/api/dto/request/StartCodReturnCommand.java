package com.project.order_and_delivery_management.cod.api.dto.request;

import com.project.order_and_delivery_management.core.constant.ShippingFeePayer;
import java.time.Instant;

public record StartCodReturnCommand(
        Long orderId,
        Long assignmentId,
        Long shipperId,
        Long returnFeeAmount,
        ShippingFeePayer returnFeePayer,
        String currency,
        Instant startedAt
) {
}
