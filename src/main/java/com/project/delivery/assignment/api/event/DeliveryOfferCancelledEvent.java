package com.project.delivery.assignment.api.event;

import java.time.Instant;

public record DeliveryOfferCancelledEvent(
        Long offerId,
        Long orderId,
        Long shipperId,
        Instant occurredAt
) {
}
