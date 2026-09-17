package com.project.order_and_delivery_management.assignment.internal.entity;

import com.project.order_and_delivery_management.core.constant.OrderMatchingStatus;
import com.project.order_and_delivery_management.core.entity.BaseEntity;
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
        requireSearchWindow(startedAt, deadlineAt);

        OrderMatching matching = new OrderMatching();
        matching.orderId = orderId;
        matching.openWindow(startedAt, deadlineAt);
        return matching;
    }

    public boolean retry(
            Instant startedAt,
            Instant deadlineAt
    ) {
        requireSearchWindow(startedAt, deadlineAt);

        if (status == OrderMatchingStatus.OFFERING) {
            return false;
        }

        if (status != OrderMatchingStatus.EXHAUSTED) {
            throw new IllegalStateException(
                    "Matching cannot retry from status " + status
            );
        }

        openWindow(startedAt, deadlineAt);
        return true;
    }

    public boolean reassign(
            Instant startedAt,
            Instant deadlineAt
    ) {
        requireSearchWindow(startedAt, deadlineAt);

        if (status == OrderMatchingStatus.OFFERING) {
            return false;
        }

        if (status != OrderMatchingStatus.ASSIGNED) {
            throw new IllegalStateException(
                    "Matching cannot reassign from status " + status
            );
        }

        openWindow(startedAt, deadlineAt);
        return true;
    }

    public boolean scheduleNext(Instant attemptAt) {
        requireTransitionTime(attemptAt);

        if (status != OrderMatchingStatus.OFFERING) {
            throw new IllegalStateException(
                    "Matching cannot schedule an attempt from status "
                            + status
            );
        }

        if (attemptAt.isBefore(searchStartedAt)
                || attemptAt.isAfter(searchDeadlineAt)) {
            throw new IllegalArgumentException(
                    "Next attempt must be inside the search window"
            );
        }

        if (attemptAt.equals(nextAttemptAt)) {
            return false;
        }

        nextAttemptAt = attemptAt;
        return true;
    }

    public boolean assign(Instant assignedAt) {
        requireWindowTransitionTime(assignedAt);

        if (status == OrderMatchingStatus.ASSIGNED) {
            return false;
        }

        if (status != OrderMatchingStatus.OFFERING) {
            throw new IllegalStateException(
                    "Matching cannot be assigned from status " + status
            );
        }

        status = OrderMatchingStatus.ASSIGNED;
        this.assignedAt = assignedAt;
        nextAttemptAt = null;
        return true;
    }

    public boolean assignManually(Instant assignedAt) {
        requireTransitionTime(assignedAt);

        boolean allowed =
                status == OrderMatchingStatus.OFFERING
                        || status == OrderMatchingStatus.EXHAUSTED
                        || status == OrderMatchingStatus.ASSIGNED;

        if (!allowed) {
            throw new IllegalStateException(
                    "Matching cannot be manually assigned from status "
                            + status
            );
        }

        status = OrderMatchingStatus.ASSIGNED;
        this.assignedAt = assignedAt;
        nextAttemptAt = null;
        exhaustedAt = null;
        cancelledAt = null;
        return true;
    }

    public boolean exhaust(Instant exhaustedAt) {
        requireTransitionTime(exhaustedAt);

        if (status == OrderMatchingStatus.EXHAUSTED) {
            return false;
        }

        if (status != OrderMatchingStatus.OFFERING) {
            throw new IllegalStateException(
                    "Matching cannot be exhausted from status " + status
            );
        }

        if (exhaustedAt.isBefore(searchDeadlineAt)) {
            throw new IllegalArgumentException(
                    "Matching cannot be exhausted before its deadline"
            );
        }

        status = OrderMatchingStatus.EXHAUSTED;
        this.exhaustedAt = exhaustedAt;
        nextAttemptAt = null;
        return true;
    }

    public boolean cancel(Instant cancelledAt) {
        requireWindowTransitionTime(cancelledAt);

        if (status == OrderMatchingStatus.CANCELLED) {
            return false;
        }

        if (status != OrderMatchingStatus.OFFERING
                && status != OrderMatchingStatus.EXHAUSTED) {
            return false;
        }

        status = OrderMatchingStatus.CANCELLED;
        this.cancelledAt = cancelledAt;
        nextAttemptAt = null;
        return true;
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

    private void openWindow(
            Instant startedAt,
            Instant deadlineAt
    ) {
        status = OrderMatchingStatus.OFFERING;
        searchStartedAt = startedAt;
        searchDeadlineAt = deadlineAt;
        nextAttemptAt = startedAt;
        exhaustedAt = null;
        assignedAt = null;
        cancelledAt = null;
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