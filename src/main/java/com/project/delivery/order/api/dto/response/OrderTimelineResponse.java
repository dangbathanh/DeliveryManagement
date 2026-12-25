package com.project.delivery.order.api.dto.response;

import java.time.Instant;

public record OrderTimelineResponse(
        Instant pickedUpAt,
        Instant deliveryStartedAt,
        Instant deliveredAt
) {
}
