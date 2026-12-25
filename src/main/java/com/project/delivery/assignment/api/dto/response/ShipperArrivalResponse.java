package com.project.delivery.assignment.api.dto.response;

import java.time.Instant;

public record ShipperArrivalResponse(
        Long assignmentId,
        Instant pickupArrivedAt,
        Instant deliveryArrivedAt
) {
}
