package com.project.delivery.assignment.api.event;

import java.time.Instant;

public record DeliveryOfferCreatedEvent(
        Long offerId,
        Long orderId,
        String orderCode,
        Long shipperId,
        Instant expiresAt,
        Instant occurredAt
) {
}