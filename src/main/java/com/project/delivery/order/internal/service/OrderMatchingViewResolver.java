package com.project.delivery.order.internal.service;

import com.project.delivery.assignment.api.dto.response.OrderMatchingView;
import com.project.delivery.assignment.api.service.CustomerMatchingService;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.order.internal.entity.Order;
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

    public Map<Long, OrderMatchingView> resolveAllForCustomer(
            Collection<Order> orders
    ) {
        return resolveAll(orders)
                .entrySet()
                .stream()
                .collect(Collectors.toUnmodifiableMap(
                        Map.Entry::getKey,
                        entry -> entry.getValue().withoutShipperContact()
                ));
    }

    public OrderMatchingView resolveOneForCustomer(Order order) {
        if (order == null) {
            throw new IllegalArgumentException(
                    "Order must not be null"
            );
        }

        OrderMatchingView view = resolveOne(order.getId());

        if (view == null || isDeliveryInProgress(order.getStatus())) {
            return view;
        }

        return view.withoutShipperContact();
    }

    private boolean isDeliveryInProgress(OrderStatus status) {
        return switch (status) {
            case ASSIGNED, PICKED_UP, IN_DELIVERY, RETURNING -> true;
            default -> false;
        };
    }
}
