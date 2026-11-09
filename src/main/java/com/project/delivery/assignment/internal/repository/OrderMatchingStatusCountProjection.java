package com.project.delivery.assignment.internal.repository;

import com.project.delivery.core.constant.OrderMatchingStatus;

public interface OrderMatchingStatusCountProjection {

    OrderMatchingStatus getStatus();

    long getTotal();
}
