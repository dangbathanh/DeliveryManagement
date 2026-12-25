package com.project.delivery.order.api.service;

import com.project.delivery.core.constant.DeliveryFailureReason;
import com.project.delivery.order.api.dto.response.AssignedOrderSnapshot;
import com.project.delivery.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.delivery.order.api.dto.response.OfferOrderPreview;
import com.project.delivery.order.api.dto.response.OfferOrderSnapshot;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

public interface OrderAssignmentService {

    AssignmentOrderStateSnapshot lockForAssignmentProcessing(
            Long orderId
    );

    void assign(Long orderId, Instant assignedAt);

    Map<Long, OfferOrderPreview> getOfferPreviews(
            Set<Long> orderIds
    );

    Map<Long, OfferOrderSnapshot> getOfferOrders(Set<Long> orderIds);

    AssignedOrderSnapshot getAssignedOrder(
            Long orderId
    );

    AssignmentOrderStateSnapshot lockOwnedForMatchingRetry(
            Long orderId,
            Long customerId
    );

    void releaseForReassignment(Long orderId);

    void markPickedUp(Long orderId, Instant pickedUpAt);

    void startDelivery(Long orderId, Instant deliveryStartedAt);

    AssignmentOrderStateSnapshot markDelivered(
            Long orderId,
            Instant deliveredAt
    );

    AssignmentOrderStateSnapshot startReturn(
            Long orderId,
            DeliveryFailureReason reason,
            String note,
            Instant startedAt
    );

    AssignmentOrderStateSnapshot markReturned(Long orderId, Instant returnedAt);

    AssignedOrderSnapshot getCompletedAssignmentOrder(Long orderId);

}