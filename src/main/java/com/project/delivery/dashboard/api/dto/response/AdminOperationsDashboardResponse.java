package com.project.delivery.dashboard.api.dto.response;

import java.time.Instant;

public record AdminOperationsDashboardResponse(
        Instant generatedAt,
        OrderDashboardStatisticsResponse orders,
        MatchingDashboardStatisticsResponse matching,
        AssignmentDashboardStatisticsResponse assignments,
        ShipperDashboardStatisticsResponse shippers
) {
}
