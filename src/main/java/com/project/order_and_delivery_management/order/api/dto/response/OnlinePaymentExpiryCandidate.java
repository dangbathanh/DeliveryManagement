package com.project.order_and_delivery_management.order.api.dto.response;

import java.time.Instant;

public record OnlinePaymentExpiryCandidate(
        Long orderId,
        Instant paymentDueAt
) {
}