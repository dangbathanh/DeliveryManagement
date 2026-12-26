package com.project.delivery.realtime.internal.model;

import com.project.delivery.realtime.api.dto.response.DeliveryTrackingRealtimeResponse;

public record DeliveryTrackingBroadcast(
        Long customerId,
        DeliveryTrackingRealtimeResponse message
) {
}
