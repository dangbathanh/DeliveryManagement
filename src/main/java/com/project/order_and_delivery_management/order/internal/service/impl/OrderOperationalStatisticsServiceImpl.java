package com.project.order_and_delivery_management.order.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.OrderStatus;
import com.project.order_and_delivery_management.order.api.dto.response.OrderOperationalStatisticsResponse;
import com.project.order_and_delivery_management.order.api.dto.response.OrderPeriodStatisticsResponse;
import com.project.order_and_delivery_management.order.api.service.OrderOperationalStatisticsService;
import com.project.order_and_delivery_management.order.internal.repository.OrderRepository;
import com.project.order_and_delivery_management.order.internal.repository.OrderStatusCountProjection;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderOperationalStatisticsServiceImpl
        implements OrderOperationalStatisticsService {

    private final OrderRepository orderRepository;

    @Override
    public OrderOperationalStatisticsResponse getStatistics() {
        Map<OrderStatus, Long> counts = emptyCounts();

        for (OrderStatusCountProjection projection
                : orderRepository.countOperationalOrdersByStatus()) {
            counts.put(projection.getStatus(), projection.getTotal());
        }

        long total = counts.values().stream()
                .mapToLong(Long::longValue)
                .sum();

        return new OrderOperationalStatisticsResponse(
                total,
                counts.get(OrderStatus.PENDING_PAYMENT),
                counts.get(OrderStatus.CREATED),
                counts.get(OrderStatus.ASSIGNED),
                counts.get(OrderStatus.PICKED_UP),
                counts.get(OrderStatus.IN_DELIVERY),
                counts.get(OrderStatus.DELIVERED),
                counts.get(OrderStatus.RETURNING),
                counts.get(OrderStatus.RETURNED),
                counts.get(OrderStatus.CANCELLED)
        );
    }

    @Override
    public OrderPeriodStatisticsResponse getPeriodStatistics(
            Instant from,
            Instant to
    ) {
        validatePeriod(from, to);

        return new OrderPeriodStatisticsResponse(
                orderRepository
                        .countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                                from,
                                to
                        ),
                orderRepository
                        .countByDeliveredAtGreaterThanEqualAndDeliveredAtLessThan(
                                from,
                                to
                        ),
                orderRepository
                        .countByReturnedAtGreaterThanEqualAndReturnedAtLessThan(
                                from,
                                to
                        ),
                orderRepository
                        .countByCancelledAtGreaterThanEqualAndCancelledAtLessThan(
                                from,
                                to
                        )
        );
    }

    private Map<OrderStatus, Long> emptyCounts() {
        Map<OrderStatus, Long> counts = new EnumMap<>(OrderStatus.class);

        for (OrderStatus status : OrderStatus.values()) {
            counts.put(status, 0L);
        }

        return counts;
    }

    private void validatePeriod(Instant from, Instant to) {
        if (from == null || to == null || !to.isAfter(from)) {
            throw new IllegalArgumentException(
                    "Statistics period must satisfy from < to"
            );
        }
    }
}
