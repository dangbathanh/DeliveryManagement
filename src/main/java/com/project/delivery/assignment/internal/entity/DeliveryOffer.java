package com.project.delivery.assignment.internal.entity;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.DeliveryOfferStatus;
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
@Table(name = "delivery_offers")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@FieldDefaults(level = AccessLevel.PRIVATE)
@SQLRestriction("is_deleted = false")
public class DeliveryOffer extends BaseEntity {

    @Column(name = "matching_id", nullable = false)
    Long matchingId;

    @Column(name = "order_id", nullable = false)
    Long orderId;

    @Column(name = "shipper_id", nullable = false)
    Long shipperId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    DeliveryOfferStatus status;

    @Column(name = "pickup_distance_meters", nullable = false)
    long pickupDistanceMeters;

    @Column(
            name = "candidate_location_updated_at",
            nullable = false
    )
    Instant candidateLocationUpdatedAt;

    @Column(name = "offered_at", nullable = false)
    Instant offeredAt;

    @Column(name = "expires_at", nullable = false)
    Instant expiresAt;

    @Column(name = "responded_at")
    Instant respondedAt;

    public static DeliveryOffer create(
            Long matchingId,
            Long orderId,
            Long shipperId,
            long pickupDistanceMeters,
            Instant candidateLocationUpdatedAt,
            Instant offeredAt,
            Instant expiresAt
    ) {
        requireId(matchingId, "Matching ID");
        requireId(orderId, "Order ID");
        requireId(shipperId, "Shipper ID");

        if (pickupDistanceMeters < 0) {
            throw new IllegalArgumentException(
                    "Pickup distance cannot be negative"
            );
        }

        if (candidateLocationUpdatedAt == null
                || offeredAt == null
                || expiresAt == null
                || !expiresAt.isAfter(offeredAt)) {
            throw new IllegalArgumentException(
                    "Offer timestamps are invalid"
            );
        }

        DeliveryOffer offer = new DeliveryOffer();
        offer.matchingId = matchingId;
        offer.orderId = orderId;
        offer.shipperId = shipperId;
        offer.status = DeliveryOfferStatus.PENDING;
        offer.pickupDistanceMeters = pickupDistanceMeters;
        offer.candidateLocationUpdatedAt = candidateLocationUpdatedAt;
        offer.offeredAt = offeredAt;
        offer.expiresAt = expiresAt;
        return offer;
    }

    public boolean isPending() {
        return status == DeliveryOfferStatus.PENDING;
    }

    public Instant getDisplayExpiresAt() {
        Instant displayExpiresAt =
                offeredAt.plus(BaseConstant.DELIVERY_OFFER_TTL);

        return displayExpiresAt.isBefore(expiresAt)
                ? displayExpiresAt
                : expiresAt;
    }

    public boolean isExpiredAt(Instant now) {
        requireResponseTime(now);
        return !now.isBefore(expiresAt);
    }

    public boolean accept(Instant acceptedAt) {
        requireResponseTime(acceptedAt);

        if (status == DeliveryOfferStatus.ACCEPTED) {
            return false;
        }

        requirePending("accept");

        if (isExpiredAt(acceptedAt)) {
            throw new IllegalStateException(
                    "Expired Offer cannot be accepted"
            );
        }

        status = DeliveryOfferStatus.ACCEPTED;
        respondedAt = acceptedAt;
        return true;
    }

    public boolean reject(Instant rejectedAt) {
        requireResponseTime(rejectedAt);

        if (status == DeliveryOfferStatus.REJECTED) {
            return false;
        }

        requirePending("reject");

        /*
         * Manual reject và timeout cùng persist REJECTED.
         * Vì vậy reject vẫn hợp lệ khi rejectedAt >= expiresAt.
         */
        status = DeliveryOfferStatus.REJECTED;
        respondedAt = rejectedAt;
        return true;
    }

    public boolean cancel(Instant cancelledAt) {
        requireResponseTime(cancelledAt);

        if (status == DeliveryOfferStatus.CANCELLED) {
            return false;
        }

        if (status != DeliveryOfferStatus.PENDING) {
            return false;
        }

        status = DeliveryOfferStatus.CANCELLED;
        respondedAt = cancelledAt;
        return true;
    }

    private void requirePending(String transition) {
        if (status != DeliveryOfferStatus.PENDING) {
            throw new IllegalStateException(
                    "Offer cannot " + transition
                            + " from status " + status
            );
        }
    }

    private void requireResponseTime(Instant responseTime) {
        if (responseTime == null) {
            throw new IllegalArgumentException(
                    "Offer response time is required"
            );
        }

        if (offeredAt != null
                && responseTime.isBefore(offeredAt)) {
            throw new IllegalArgumentException(
                    "Offer response time cannot precede offered time"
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