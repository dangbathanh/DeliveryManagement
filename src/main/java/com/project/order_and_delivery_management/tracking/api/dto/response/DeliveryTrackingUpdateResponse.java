package com.project.order_and_delivery_management.tracking.api.dto.response;

public record DeliveryTrackingUpdateResponse(
        boolean accepted,
        boolean published,
        DeliveryTrackingLocationResponse location
) {
}