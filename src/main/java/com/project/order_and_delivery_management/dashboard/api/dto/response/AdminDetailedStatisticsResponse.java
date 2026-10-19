package com.project.order_and_delivery_management.dashboard.api.dto.response;

import java.time.Instant;

public record AdminDetailedStatisticsResponse(
        Instant generatedAt,
        Instant from,
        Instant to,
        OrderPeriodDashboardStatisticsResponse orders,
        MatchingPeriodDashboardStatisticsResponse matching,
        AssignmentPeriodDashboardStatisticsResponse assignments,
        ShipperPeriodDashboardStatisticsResponse shippers
) {
}
