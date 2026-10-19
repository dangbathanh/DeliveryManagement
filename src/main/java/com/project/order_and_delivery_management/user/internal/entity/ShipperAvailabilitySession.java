package com.project.order_and_delivery_management.user.internal.entity;

import com.project.order_and_delivery_management.core.constant.ShipperAvailabilitySessionEndReason;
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

import java.time.Duration;
import java.time.Instant;

@Entity
@Table(name = "shipper_availability_sessions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@FieldDefaults(level = AccessLevel.PRIVATE)
@SQLRestriction("is_deleted = false")
public class ShipperAvailabilitySession extends BaseEntity {

    @Column(name = "shipper_id", nullable = false, updatable = false)
    Long shipperId;

    @Column(name = "started_at", nullable = false, updatable = false)
    Instant startedAt;

    @Column(name = "duration_millis")
    Long durationMillis;

    @Column(name = "ended_at")
    Instant endedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "end_reason", length = 40)
    ShipperAvailabilitySessionEndReason endReason;

    public static ShipperAvailabilitySession start(
            Long shipperId,
            Instant startedAt
    ) {
        if (shipperId == null || shipperId <= 0) {
            throw new IllegalArgumentException(
                    "Shipper ID must be greater than zero"
            );
        }

        if (startedAt == null) {
            throw new IllegalArgumentException(
                    "Availability session start time is required"
            );
        }

        ShipperAvailabilitySession session =
                new ShipperAvailabilitySession();

        session.shipperId = shipperId;
        session.startedAt = startedAt;

        return session;
    }

    public void close(
            Instant endedAt,
            ShipperAvailabilitySessionEndReason endReason
    ) {
        if (!isOpen()) {
            throw new IllegalStateException(
                    "Availability session is already closed"
            );
        }

        if (endedAt == null) {
            throw new IllegalArgumentException(
                    "Availability session end time is required"
            );
        }

        if (endedAt.isBefore(startedAt)) {
            throw new IllegalArgumentException(
                    "Availability session cannot end before it starts"
            );
        }

        if (endReason == null) {
            throw new IllegalArgumentException(
                    "Availability session end reason is required"
            );
        }

        this.endedAt = endedAt;
        this.durationMillis =
                Duration.between(startedAt, endedAt).toMillis();
        this.endReason = endReason;
    }

    public boolean isOpen() {
        return endedAt == null;
    }

    public long getCompletedDurationSeconds() {
        if (durationMillis == null) {
            throw new IllegalStateException(
                    "Open availability session has no completed duration"
            );
        }

        return durationMillis / 1_000;
    }

}