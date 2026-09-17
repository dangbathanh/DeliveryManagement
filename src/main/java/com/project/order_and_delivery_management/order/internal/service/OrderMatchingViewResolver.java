package com.project.order_and_delivery_management.order.internal.service;

import com.project.order_and_delivery_management.assignment.api.dto.response.OrderMatchingView;
import com.project.order_and_delivery_management.assignment.api.service.CustomerMatchingService;
import com.project.order_and_delivery_management.order.internal.entity.Order;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderMatchingViewResolver {

    private final CustomerMatchingService customerMatchingService;

    public Map<Long, OrderMatchingView> resolveAll(
            Collection<Order> orders
    ) {
        if (orders == null) {
            throw new IllegalArgumentException(
                    "Orders must not be null"
            );
        }

        if (orders.isEmpty()) {
            return Map.of();
        }

        Set<Long> orderIds = orders.stream()
                .map(Order::getId)
                .collect(Collectors.toUnmodifiableSet());

        return customerMatchingService.getMatchingViews(orderIds);
    }

    public OrderMatchingView resolveOne(Long orderId) {
        if (orderId == null || orderId <= 0) {
            throw new IllegalArgumentException(
                    "Order ID must be greater than zero"
            );
        }

        return customerMatchingService
                .getMatchingViews(Set.of(orderId))
                .get(orderId);
    }
}