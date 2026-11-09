package com.project.delivery.order.api.service;

public interface OrderCancellationPolicy {

    void requireCancellationAllowed(Long orderId);
}