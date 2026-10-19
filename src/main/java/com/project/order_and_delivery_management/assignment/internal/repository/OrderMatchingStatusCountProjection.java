package com.project.order_and_delivery_management.assignment.internal.repository;

import com.project.order_and_delivery_management.core.constant.OrderMatchingStatus;

public interface OrderMatchingStatusCountProjection {

    OrderMatchingStatus getStatus();

    long getTotal();
}
