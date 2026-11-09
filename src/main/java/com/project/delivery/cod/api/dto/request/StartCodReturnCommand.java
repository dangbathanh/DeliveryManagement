package com.project.delivery.cod.api.dto.request;

import com.project.delivery.core.constant.ShippingFeePayer;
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
