package com.project.delivery.assignment.internal.entity;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.DeliveryAssignmentCancelledBy;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.core.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;

@Entity
@Table(name = "delivery_assignments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@FieldDefaults(level = AccessLevel.PRIVATE)
@SQLRestriction("is_deleted = false")
public class DeliveryAssignment extends BaseEntity {

    @Column(name = "order_id", nullable = false)
    Long orderId;

    @Column(name = "shipper_id", nullable = false)
    Long shipperId;

    @Column(name = "offer_id")
    Long offerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    DeliveryAssignmentStatus status;

    @Column(name = "assigned_at", nullable = false)
    Instant assignedAt;

    @Column(name = "pickup_arrived_at")
    Instant pickupArrivedAt;

    @Column(name = "picked_up_at")
    Instant pickedUpAt;

    @Column(name = "delivery_started_at")
    Instant deliveryStartedAt;

    @Column(name = "delivery_arrived_at")
    Instant deliveryArrivedAt;

    @Column(name = "ended_at")
    Instant endedAt;


    @Enumerated(EnumType.STRING)
    @Column(name = "cancelled_by", length = 30)
    DeliveryAssignmentCancelledBy cancelledBy;

    @Column(name = "return_started_at")
    Instant returnStartedAt;

    @Column(
            name = "cancellation_reason",
            length = BaseConstant.ASSIGNMENT_CANCELLATION_REASON_MAX_LENGTH
    )
    String cancellationReason;

    public static DeliveryAssignment create(
            Long orderId,
            Long shipperId,
            Long offerId,
            Instant assignedAt
    ) {
        requireId(orderId, "Order ID");
        requireId(shipperId, "Shipper ID");
        requireId(offerId, "Offer ID");
        requireAssignedAt(assignedAt);

        return initialize(
                orderId,
                shipperId,
                offerId,
                assignedAt
        );
    }

    public static DeliveryAssignment createManually(
            Long orderId,
            Long shipperId,
            Instant assignedAt
    ) {
        requireId(orderId, "Order ID");
        requireId(shipperId, "Shipper ID");
        requireAssignedAt(assignedAt);

        return initialize(
                orderId,
                shipperId,
                null,
                assignedAt
        );
    }

    public void markPickupArrived(Instant arrivedAt) {
        if (status != DeliveryAssignmentStatus.ACTIVE || pickedUpAt != null) {
            throw new IllegalStateException("Assignment is not waiting for pickup");
        }

        requireArrivalAfter(assignedAt, arrivedAt);
        pickupArrivedAt = arrivedAt;
    }

    public void markDeliveryArrived(Instant arrivedAt) {
        if (status != DeliveryAssignmentStatus.ACTIVE
                || deliveryStartedAt == null
                || returnStartedAt != null) {
            throw new IllegalStateException("Assignment is not in delivery");
        }

        requireArrivalAfter(deliveryStartedAt, arrivedAt);
        deliveryArrivedAt = arrivedAt;
    }

    private static void requireArrivalAfter(Instant previousStepAt, Instant arrivedAt) {
        if (arrivedAt == null || arrivedAt.isBefore(previousStepAt)) {
            throw new IllegalArgumentException("Assignment arrival cannot precede the previous step");
        }
    }

    public boolean markPickedUp(Instant pickedUpAt) {
        if (this.pickedUpAt != null) {
            return false;
        }

        if (status != DeliveryAssignmentStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Only an active Assignment can be picked up"
            );
        }

        if (pickedUpAt == null) {
            throw new IllegalArgumentException(
                    "Assignment pickup time is required"
            );
        }

        if (pickedUpAt.isBefore(assignedAt)) {
            throw new IllegalArgumentException(
                    "Assignment pickup cannot precede assignment time"
            );
        }

        this.pickedUpAt = pickedUpAt;
        return true;
    }

    public void cancelByShipper(
            Instant cancelledAt,
            String reason
    ) {
        cancel(
                DeliveryAssignmentCancelledBy.SHIPPER,
                cancelledAt,
                reason
        );
    }

    public void cancelByAdmin(
            Instant cancelledAt,
            String reason
    ) {
        cancel(
                DeliveryAssignmentCancelledBy.ADMIN,
                cancelledAt,
                reason
        );
    }

    private void cancel(
            DeliveryAssignmentCancelledBy cancelledBy,
            Instant cancelledAt,
            String reason
    ) {
        if (pickedUpAt != null) {
            throw new IllegalStateException(
                    "Assignment cannot be cancelled after pickup"
            );
        }

        if (cancelledBy == null || cancelledAt == null) {
            throw new IllegalArgumentException(
                    "Assignment cancellation data is required"
            );
        }

        if (cancelledAt.isBefore(assignedAt)) {
            throw new IllegalArgumentException(
                    "Assignment cancellation cannot precede assignment time"
            );
        }

        status = status.transitionTo(DeliveryAssignmentStatus.CANCELLED);
        endedAt = cancelledAt;
        this.cancelledBy = cancelledBy;
        cancellationReason = normalizeCancellationReason(reason);
    }

    private static String normalizeCancellationReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return null;
        }

        String normalized = reason.trim();

        if (normalized.length()
                > BaseConstant.ASSIGNMENT_CANCELLATION_REASON_MAX_LENGTH) {
            throw new IllegalArgumentException(
                    "Assignment cancellation reason is too long"
            );
        }

        return normalized;
    }

    private static void requireId(
            Long id,
            String fieldName
    ) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    fieldName + " must be greater than zero"
            );
        }
    }

    public boolean markDeliveryStarted(Instant deliveryStartedAt) {
        if (this.deliveryStartedAt != null) {
            return false;
        }

        if (status != DeliveryAssignmentStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Only an active Assignment can start delivery"
            );
        }

        if (pickedUpAt == null) {
            throw new IllegalStateException(
                    "Assignment cannot start delivery before pickup"
            );
        }

        if (deliveryStartedAt == null) {
            throw new IllegalArgumentException(
                    "Assignment delivery start time is required"
            );
        }

        if (deliveryStartedAt.isBefore(pickedUpAt)) {
            throw new IllegalArgumentException(
                    "Assignment delivery cannot start before pickup"
            );
        }

        this.deliveryStartedAt = deliveryStartedAt;
        return true;
    }

    public boolean complete(Instant completedAt) {

        if (returnStartedAt != null) {
            throw new IllegalStateException(
                    "Returning Assignment must use return completion");
        }

        if (status == DeliveryAssignmentStatus.COMPLETED) {
            return false;
        }

        if (pickedUpAt == null || deliveryStartedAt == null) {
            throw new IllegalStateException(
                    "Assignment cannot be completed before delivery starts"
            );
        }

        if (completedAt == null) {
            throw new IllegalArgumentException(
                    "Assignment completion time is required"
            );
        }

        if (completedAt.isBefore(deliveryStartedAt)) {
            throw new IllegalArgumentException(
                    "Assignment completion cannot precede delivery start"
            );
        }

        status = status.transitionTo(DeliveryAssignmentStatus.COMPLETED);
        endedAt = completedAt;
        return true;
    }

    public boolean markReturnStarted(Instant startedAt) {
        if (returnStartedAt != null) {
            return false;
        }

        if (status != DeliveryAssignmentStatus.ACTIVE || endedAt != null) {
            throw new IllegalStateException("Only an active Assignment can start return");
        }

        if (pickedUpAt == null || deliveryStartedAt == null) {
            throw new IllegalStateException("Assignment cannot return before delivery");
        }

        if (startedAt == null || startedAt.isBefore(deliveryStartedAt)) {
            throw new IllegalArgumentException(
                    "Assignment return cannot precede delivery start");
        }

        returnStartedAt = startedAt;
        return true;
    }

    public boolean completeReturn(Instant completedAt) {
        if (returnStartedAt == null) {
            throw new IllegalStateException("Assignment has not started return");
        }

        if (status == DeliveryAssignmentStatus.COMPLETED) {
            return false;
        }

        if (status != DeliveryAssignmentStatus.ACTIVE || endedAt != null) {
            throw new IllegalStateException("Assignment cannot complete return");
        }

        if (completedAt == null || completedAt.isBefore(returnStartedAt)) {
            throw new IllegalArgumentException(
                    "Assignment return completion cannot precede return start");
        }

        status = status.transitionTo(DeliveryAssignmentStatus.COMPLETED);
        endedAt = completedAt;
        return true;
    }

    private static DeliveryAssignment initialize(
            Long orderId,
            Long shipperId,
            Long offerId,
            Instant assignedAt
    ) {
        DeliveryAssignment assignment = new DeliveryAssignment();
        assignment.orderId = orderId;
        assignment.shipperId = shipperId;
        assignment.offerId = offerId;
        assignment.status = DeliveryAssignmentStatus.ACTIVE;
        assignment.assignedAt = assignedAt;
        return assignment;
    }

    private static void requireAssignedAt(Instant assignedAt) {
        if (assignedAt == null) {
            throw new IllegalArgumentException(
                    "Assignment time is required"
            );
        }
    }

}