package com.project.delivery.dashboard.api.dto.response;

import java.math.BigDecimal;

public record MatchingPeriodDashboardStatisticsResponse(
        long assigned,
        long exhausted,
        long resolved,
        BigDecimal successRatePercent,
        Long averageMatchingSeconds
) {
}
