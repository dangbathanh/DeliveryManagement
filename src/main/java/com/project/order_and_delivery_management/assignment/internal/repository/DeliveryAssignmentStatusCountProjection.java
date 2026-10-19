package com.project.order_and_delivery_management.assignment.internal.repository;

import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentStatus;

public interface DeliveryAssignmentStatusCountProjection {

    DeliveryAssignmentStatus getStatus();

    long getTotal();
}
