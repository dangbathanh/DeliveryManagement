package com.project.order_and_delivery_management.user.api.dto.response;

public record ShipperOperationalStatisticsResponse(
        long activeAccounts,
        long online,
        long offline
) {
}
