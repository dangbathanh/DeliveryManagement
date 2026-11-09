package com.project.delivery.order.api.service;

import com.project.delivery.order.api.dto.response.OrderOperationalStatisticsResponse;
import com.project.delivery.order.api.dto.response.OrderPeriodStatisticsResponse;

import java.time.Instant;

public interface OrderOperationalStatisticsService {

    OrderOperationalStatisticsResponse getStatistics();

    OrderPeriodStatisticsResponse getPeriodStatistics(
            Instant from,
            Instant to
    );
}
