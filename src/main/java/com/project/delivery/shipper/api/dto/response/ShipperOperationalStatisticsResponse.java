package com.project.delivery.shipper.api.dto.response;

public record ShipperOperationalStatisticsResponse(
        long activeAccounts,
        long online,
        long offline
) {
}
