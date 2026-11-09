package com.project.delivery.order.api.dto.response;

import java.time.Instant;

public record OnlinePaymentExpiryCandidate(
        Long orderId,
        Instant paymentDueAt
) {
}