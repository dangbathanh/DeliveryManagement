package com.project.delivery.tracking.api.dto.response;

public record DeliveryTrackingUpdateResponse(
        boolean accepted,
        boolean published,
        DeliveryTrackingLocationResponse location
) {
}