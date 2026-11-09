package com.project.delivery.assignment.internal.model;

import com.project.delivery.assignment.internal.entity.DeliveryAssignment;
import com.project.delivery.order.api.dto.response.AssignmentOrderStateSnapshot;

public record LockedAssignmentDelivery(
        AssignmentOrderStateSnapshot order,
        DeliveryAssignment assignment
) {
}