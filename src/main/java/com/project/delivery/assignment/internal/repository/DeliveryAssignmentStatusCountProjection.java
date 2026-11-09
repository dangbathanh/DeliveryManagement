package com.project.delivery.assignment.internal.repository;

import com.project.delivery.core.constant.DeliveryAssignmentStatus;

public interface DeliveryAssignmentStatusCountProjection {

    DeliveryAssignmentStatus getStatus();

    long getTotal();
}
