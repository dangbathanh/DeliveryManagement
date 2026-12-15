package com.project.delivery.assignment.internal.entity;

import com.project.delivery.core.constant.AssignmentCashEntryType;
import com.project.delivery.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;

@Entity
@Table(name = "assignment_cash_entries")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@FieldDefaults(level = AccessLevel.PRIVATE)
@SQLRestriction("is_deleted = false")
public class AssignmentCashEntry extends BaseEntity {

    @Column(name = "assignment_id", nullable = false)
    Long assignmentId;

    @Column(name = "order_id", nullable = false)
    Long orderId;

    @Column(name = "shipper_id", nullable = false)
    Long shipperId;

    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", nullable = false, length = 30)
    AssignmentCashEntryType entryType;

    @Column(nullable = false)
    long amount;

    @Column(name = "recorded_at", nullable = false)
    Instant recordedAt;

    public static AssignmentCashEntry create(
            DeliveryAssignment assignment,
            AssignmentCashEntryType entryType,
            long amount,
            Instant recordedAt
    ) {
        if (assignment == null || assignment.getId() == null) {
            throw new IllegalArgumentException(
                    "Cash entry requires a persisted Assignment"
            );
        }

        if (entryType == null || recordedAt == null) {
            throw new IllegalArgumentException(
                    "Cash entry type and time are required"
            );
        }

        if (amount <= 0) {
            throw new IllegalArgumentException(
                    "Cash entry amount must be greater than zero"
            );
        }

        AssignmentCashEntry entry = new AssignmentCashEntry();
        entry.assignmentId = assignment.getId();
        entry.orderId = assignment.getOrderId();
        entry.shipperId = assignment.getShipperId();
        entry.entryType = entryType;
        entry.amount = amount;
        entry.recordedAt = recordedAt;
        return entry;
    }
}
