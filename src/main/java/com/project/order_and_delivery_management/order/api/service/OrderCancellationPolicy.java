package com.project.order_and_delivery_management.order.api.service;

public interface OrderCancellationPolicy {

    void requireCancellationAllowed(Long orderId);
}