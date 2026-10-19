package com.project.order_and_delivery_management.order.internal.repository;

import com.project.order_and_delivery_management.core.constant.OrderStatus;

public interface OrderStatusCountProjection {

    OrderStatus getStatus();

    long getTotal();
}
