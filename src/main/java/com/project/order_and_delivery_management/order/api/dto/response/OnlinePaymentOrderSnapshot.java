package com.project.order_and_delivery_management.order.api.dto.response;

import java.time.Instant;

public record OnlinePaymentOrderSnapshot(
        Long orderId,
        String orderCode,
        Long ownerCustomerId,
        Long receiverCustomerId,
        Long goodsAmount,
        Long shippingAmount,
        Long totalAmount,
        String currency,
        Instant paymentDueAt
) {
}