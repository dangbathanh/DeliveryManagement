package com.project.order_and_delivery_management.order.api.service;

import com.project.order_and_delivery_management.order.api.dto.response.OrderOperationalStatisticsResponse;
import com.project.order_and_delivery_management.order.api.dto.response.OrderPeriodStatisticsResponse;

import java.time.Instant;

public interface OrderOperationalStatisticsService {

    OrderOperationalStatisticsResponse getStatistics();

    OrderPeriodStatisticsResponse getPeriodStatistics(
            Instant from,
            Instant to
    );
}
