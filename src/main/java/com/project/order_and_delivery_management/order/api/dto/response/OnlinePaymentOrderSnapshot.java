package com.project.order_and_delivery_management.order.api.dto.response;

import java.time.Instant;

public record OnlinePaymentOrderSnapshot(
        Long orderId,
        String orderCode,
        Long payerCustomerId,
        Long shippingFeeAmount,
        String currency,
        Instant paymentDueAt
) {
}