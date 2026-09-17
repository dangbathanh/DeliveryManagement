package com.project.order_and_delivery_management.assignment.internal.service;

import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryAssignment;
import com.project.order_and_delivery_management.assignment.internal.model.LockedAssignmentDelivery;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.order_and_delivery_management.core.constant.*;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.order_and_delivery_management.order.api.service.OrderAssignmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class AssignmentDeliveryStateService {

    private final OrderAssignmentService orderService;
    private final DeliveryAssignmentRepository assignmentRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public LockedAssignmentDelivery lock(
            Long orderId,
            Long assignmentId,
            Long shipperId
    ) {
        AssignmentOrderStateSnapshot order =
                orderService.lockForAssignmentProcessing(orderId);

        DeliveryAssignment assignment = assignmentRepository
                .findByIdAndShipperIdForUpdate(assignmentId, shipperId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.DELIVERY_ASSIGNMENT_NOT_FOUND));

        boolean routingMatches = Objects.equals(assignment.getId(), assignmentId)
                && Objects.equals(assignment.getOrderId(), order.orderId())
                && Objects.equals(assignment.getShipperId(), shipperId);

        if (!routingMatches) {
            throw new IllegalStateException("Assignment routing is inconsistent");
        }

        if (assignment.getStatus() == DeliveryAssignmentStatus.CANCELLED) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.DELIVERY_ACTION_NOT_ALLOWED);
        }

        requireCompatible(order, assignment);
        return new LockedAssignmentDelivery(order, assignment);
    }

    public void requireProofAllowed(
            AssignmentOrderStateSnapshot order,
            DeliveryProofType proofType
    ) {
        boolean allowed = switch (proofType) {
            case PICKUP -> switch (order.status()) {
                case ASSIGNED, PICKED_UP, IN_DELIVERY,
                     DELIVERED, RETURNING, RETURNED -> true;
                default -> false;
            };
            case DELIVERY -> order.status() == OrderStatus.IN_DELIVERY
                    || order.status() == OrderStatus.DELIVERED;
            case DELIVERY_FAILED -> order.status() == OrderStatus.IN_DELIVERY
                    || order.status() == OrderStatus.RETURNING
                    || order.status() == OrderStatus.RETURNED;
            case RETURN -> order.status() == OrderStatus.RETURNING
                    || order.status() == OrderStatus.RETURNED;
        };

        if (!allowed) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.DELIVERY_ACTION_NOT_ALLOWED);
        }
    }

    public void requireCompatible(
            AssignmentOrderStateSnapshot order,
            DeliveryAssignment assignment
    ) {
        DeliveryAssignmentStatus expectedStatus = switch (order.status()) {
            case ASSIGNED, PICKED_UP, IN_DELIVERY, RETURNING ->
                    DeliveryAssignmentStatus.ACTIVE;
            case DELIVERED, RETURNED -> DeliveryAssignmentStatus.COMPLETED;
            default -> throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.DELIVERY_ACTION_NOT_ALLOWED);
        };

        if (assignment.getStatus() != expectedStatus) {
            throw new IllegalStateException(
                    "Order and Assignment statuses are inconsistent");
        }

        requirePickupTimes(order, assignment);
        requireDeliveryTimes(order, assignment);
        requireReturnTimes(order, assignment);

        Instant expectedEnd = switch (order.status()) {
            case DELIVERED -> order.deliveredAt();
            case RETURNED -> order.returnedAt();
            default -> null;
        };

        if (!Objects.equals(assignment.getEndedAt(), expectedEnd)) {
            throw new IllegalStateException(
                    "Order and Assignment completion times are inconsistent");
        }

        if (expectedStatus == DeliveryAssignmentStatus.COMPLETED
                && expectedEnd == null) {
            throw new IllegalStateException("Completed Assignment has no end time");
        }
    }

    private void requirePickupTimes(
            AssignmentOrderStateSnapshot order,
            DeliveryAssignment assignment
    ) {
        if (order.status() == OrderStatus.ASSIGNED) {
            if (order.pickedUpAt() != null || assignment.getPickedUpAt() != null) {
                throw new IllegalStateException("ASSIGNED Order contains pickup time");
            }
            return;
        }

        requireSameTime(order.pickedUpAt(), assignment.getPickedUpAt());
        requireTimeline(assignment.getAssignedAt(), assignment.getPickedUpAt());
    }

    private void requireDeliveryTimes(
            AssignmentOrderStateSnapshot order,
            DeliveryAssignment assignment
    ) {
        boolean beforeDelivery = order.status() == OrderStatus.ASSIGNED
                || order.status() == OrderStatus.PICKED_UP;

        if (beforeDelivery) {
            if (order.deliveryStartedAt() != null
                    || assignment.getDeliveryStartedAt() != null) {
                throw new IllegalStateException("Order has premature delivery time");
            }
        } else {
            requireSameTime(
                    order.deliveryStartedAt(), assignment.getDeliveryStartedAt());
            requireTimeline(order.pickedUpAt(), order.deliveryStartedAt());
        }

        if (order.status() == OrderStatus.DELIVERED) {
            requireTimeline(order.deliveryStartedAt(), order.deliveredAt());
        } else if (order.deliveredAt() != null) {
            throw new IllegalStateException("Undelivered Order contains deliveredAt");
        }
    }

    private void requireReturnTimes(
            AssignmentOrderStateSnapshot order,
            DeliveryAssignment assignment
    ) {
        boolean returning = order.status() == OrderStatus.RETURNING
                || order.status() == OrderStatus.RETURNED;

        if (!returning) {
            if (order.returnStartedAt() != null
                    || assignment.getReturnStartedAt() != null) {
                throw new IllegalStateException("Order has premature return time");
            }
            if (order.returnedAt() != null
                    || order.deliveryFailureReason() != null) {
                throw new IllegalStateException("Order has premature return metadata");
            }
            return;
        }

        requireSameTime(order.returnStartedAt(), assignment.getReturnStartedAt());
        requireTimeline(order.deliveryStartedAt(), order.returnStartedAt());

        if (order.deliveryFailureReason() == null) {
            throw new IllegalStateException("Returning Order has no failure reason");
        }

        if (order.status() == OrderStatus.RETURNED) {
            requireTimeline(order.returnStartedAt(), order.returnedAt());
        } else if (order.returnedAt() != null) {
            throw new IllegalStateException("RETURNING Order contains returnedAt");
        }
    }

    private void requireSameTime(Instant first, Instant second) {
        if (first == null || !first.equals(second)) {
            throw new IllegalStateException("Order and Assignment times do not match");
        }
    }

    private void requireTimeline(Instant earlier, Instant later) {
        if (earlier == null || later == null || later.isBefore(earlier)) {
            throw new IllegalStateException("Delivery timeline is inconsistent");
        }
    }
}