package com.project.delivery.dashboard.api.dto.response;

import java.math.BigDecimal;

public record OrderPeriodDashboardStatisticsResponse(
        long created,
        long delivered,
        long returned,
        long cancelled,
        long deliveryOutcomes,
        BigDecimal deliverySuccessRatePercent,
        BigDecimal returnRatePercent
) {
}
