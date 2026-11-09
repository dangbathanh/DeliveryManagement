package com.project.delivery.order.internal.repository;

import com.project.delivery.core.constant.OrderStatus;

public interface OrderStatusCountProjection {

    OrderStatus getStatus();

    long getTotal();
}
