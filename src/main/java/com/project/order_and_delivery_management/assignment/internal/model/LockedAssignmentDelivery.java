package com.project.order_and_delivery_management.assignment.internal.model;

import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryAssignment;
import com.project.order_and_delivery_management.order.api.dto.response.AssignmentOrderStateSnapshot;

public record LockedAssignmentDelivery(
        AssignmentOrderStateSnapshot order,
        DeliveryAssignment assignment
) {
}