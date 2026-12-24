package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.internal.entity.DeliveryAssignment;
import com.project.delivery.assignment.internal.entity.OrderMatching;
import com.project.delivery.core.constant.OrderMatchingStatus;
import com.project.delivery.order.api.dto.response.AssignmentOrderStateSnapshot;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AssignmentStateGuard {

    public static void requireConsistent(AssignmentOrderStateSnapshot order, OrderMatching matching) {
        OrderMatchingStatus matchingStatus = matching.getStatus();

        boolean consistent = switch (order.status()) {
            case PENDING_PAYMENT -> false;
            case CREATED -> matchingStatus == OrderMatchingStatus.OFFERING
                    || matchingStatus == OrderMatchingStatus.EXHAUSTED;
            case ASSIGNED, PICKED_UP, IN_DELIVERY, DELIVERED, RETURNING, RETURNED ->
                    matchingStatus == OrderMatchingStatus.ASSIGNED;
            case CANCELLED -> matchingStatus == OrderMatchingStatus.CANCELLED;
        };

        if (!consistent) {
            throw new IllegalStateException(
                    "Order " + matching.getOrderId() + " is " + order.status()
                            + " but its Matching is " + matchingStatus
            );
        }
    }

    public static void requireConsistent(
            AssignmentOrderStateSnapshot order,
            OrderMatching matching,
            DeliveryAssignment activeAssignment
    ) {
        requireConsistent(order, matching);

        boolean activeExpected = switch (order.status()) {
            case ASSIGNED, PICKED_UP, IN_DELIVERY, RETURNING -> true;
            case PENDING_PAYMENT, CREATED, DELIVERED, RETURNED, CANCELLED -> false;
        };

        if (activeExpected != (activeAssignment != null)) {
            throw new IllegalStateException(
                    "Order " + matching.getOrderId() + " is " + order.status()
                            + (activeExpected ? " without" : " with") + " an active Assignment"
            );
        }
    }
}
