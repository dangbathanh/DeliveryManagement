package com.project.delivery.assignment.internal.event;

public record DeliveryOfferRejectedEvent(
        Long matchingId,
        Long orderId
) {
}
