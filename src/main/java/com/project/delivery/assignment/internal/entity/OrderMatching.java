package com.project.delivery.assignment.internal.entity;

import com.project.delivery.core.constant.OrderMatchingStatus;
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
@Table(name = "order_matchings")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@FieldDefaults(level = AccessLevel.PRIVATE)
@SQLRestriction("is_deleted = false")
public class OrderMatching extends BaseEntity {

    @Column(name = "order_id", nullable = false)
    Long orderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    OrderMatchingStatus status;

    @Column(name = "search_started_at", nullable = false)
    Instant searchStartedAt;

    @Column(name = "search_deadline_at", nullable = false)
    Instant searchDeadlineAt;

    @Column(name = "next_attempt_at")
    Instant nextAttemptAt;

    @Column(name = "exhausted_at")
    Instant exhaustedAt;

    @Column(name = "assigned_at")
    Instant assignedAt;

    @Column(name = "cancelled_at")
    Instant cancelledAt;

    public static OrderMatching start(
            Long orderId,
            Instant startedAt,
            Instant deadlineAt
    ) {
        requireId(orderId, "Order ID");

        OrderMatching matching = new OrderMatching();
        matching.orderId = orderId;
        matching.status = OrderMatchingStatus.OFFERING;
        matching.openWindow(startedAt, deadlineAt);
        return matching;
    }

    public void retry(Instant startedAt, Instant deadlineAt) {
        requireStatus(OrderMatchingStatus.EXHAUSTED);
        status = status.transitionTo(OrderMatchingStatus.OFFERING);
        openWindow(startedAt, deadlineAt);
    }

    public void reassign(Instant startedAt, Instant deadlineAt) {
        requireStatus(OrderMatchingStatus.ASSIGNED);
        status = status.transitionTo(OrderMatchingStatus.OFFERING);
        openWindow(startedAt, deadlineAt);
    }

    public void scheduleNext(Instant attemptAt) {
        requireStatus(OrderMatchingStatus.OFFERING);
        requireWindowTransitionTime(attemptAt);

        nextAttemptAt = attemptAt.isBefore(searchDeadlineAt) ? attemptAt : searchDeadlineAt;
    }

    public void assign(Instant assignedAt) {
        requireStatus(OrderMatchingStatus.OFFERING);
        requireWindowTransitionTime(assignedAt);

        status = status.transitionTo(OrderMatchingStatus.ASSIGNED);
        this.assignedAt = assignedAt;
        nextAttemptAt = null;
    }

    public void assignManually(Instant assignedAt) {
        requireTransitionTime(assignedAt);

        status = status.transitionTo(OrderMatchingStatus.ASSIGNED);
        this.assignedAt = assignedAt;
        nextAttemptAt = null;
        exhaustedAt = null;
    }

    public void exhaust(Instant exhaustedAt) {
        if (!isDeadlineReachedAt(exhaustedAt)) {
            throw new IllegalArgumentException("Matching cannot be exhausted before its deadline");
        }

        status = status.transitionTo(OrderMatchingStatus.EXHAUSTED);
        this.exhaustedAt = exhaustedAt;
        nextAttemptAt = null;
    }

    public void cancel(Instant cancelledAt) {
        requireWindowTransitionTime(cancelledAt);

        status = status.transitionTo(OrderMatchingStatus.CANCELLED);
        this.cancelledAt = cancelledAt;
        nextAttemptAt = null;
    }

    public boolean isDueAt(Instant now) {
        requireTransitionTime(now);

        return status == OrderMatchingStatus.OFFERING
                && nextAttemptAt != null
                && !now.isBefore(nextAttemptAt);
    }

    public boolean isDeadlineReachedAt(Instant now) {
        requireTransitionTime(now);
        return !now.isBefore(searchDeadlineAt);
    }

    private void openWindow(Instant startedAt, Instant deadlineAt) {
        requireSearchWindow(startedAt, deadlineAt);

        searchStartedAt = startedAt;
        searchDeadlineAt = deadlineAt;
        nextAttemptAt = startedAt;
        exhaustedAt = null;
        assignedAt = null;
        cancelledAt = null;
    }

    private void requireStatus(OrderMatchingStatus expected) {
        if (status != expected) {
            throw new IllegalStateException("Matching must be " + expected + " but is " + status);
        }
    }

    private void requireWindowTransitionTime(Instant transitionTime) {
        requireTransitionTime(transitionTime);

        if (searchStartedAt != null
                && transitionTime.isBefore(searchStartedAt)) {
            throw new IllegalArgumentException(
                    "Matching transition cannot precede search start"
            );
        }
    }

    private static void requireSearchWindow(
            Instant startedAt,
            Instant deadlineAt
    ) {
        if (startedAt == null
                || deadlineAt == null
                || !deadlineAt.isAfter(startedAt)) {
            throw new IllegalArgumentException(
                    "Matching search window is invalid"
            );
        }
    }

    private static void requireTransitionTime(Instant transitionTime) {
        if (transitionTime == null) {
            throw new IllegalArgumentException(
                    "Matching transition time is required"
            );
        }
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
}