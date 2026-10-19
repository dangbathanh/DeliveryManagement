package com.project.order_and_delivery_management.payment.internal.entity;

import com.project.order_and_delivery_management.core.constant.RefundStatus;
import com.project.order_and_delivery_management.core.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;

@Entity
@Table(name = "payment_refunds")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@SQLRestriction("is_deleted = false")
public class Refund extends BaseEntity {

    @Column(name = "payment_id", nullable = false, unique = true)
    private Long paymentId;

    @Column(name = "order_id", nullable = false, unique = true)
    private Long orderId;

    @Column(name = "recipient_customer_id", nullable = false)
    private Long recipientCustomerId;

    @Column(nullable = false)
    private Long amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RefundStatus status;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt;

    @Column(name = "processing_at")
    private Instant processingAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "manual_review_at")
    private Instant manualReviewAt;

    @Column(name = "manual_review_reason", length = 255)
    private String manualReviewReason;

    public static Refund create(
            Long paymentId,
            Long orderId,
            Long recipientCustomerId,
            Long amount,
            String currency,
            Instant requestedAt
    ) {
        requirePositiveId(paymentId, "Payment ID");
        requirePositiveId(orderId, "Order ID");
        requirePositiveId(
                recipientCustomerId,
                "Recipient Customer ID"
        );

        if (amount == null || amount <= 0) {
            throw new IllegalArgumentException(
                    "Refund amount must be greater than zero"
            );
        }

        requireText(currency, "Refund currency");

        if (requestedAt == null) {
            throw new IllegalArgumentException(
                    "Refund requested time is required"
            );
        }

        Refund refund = new Refund();
        refund.paymentId = paymentId;
        refund.orderId = orderId;
        refund.recipientCustomerId = recipientCustomerId;
        refund.amount = amount;
        refund.currency = currency;
        refund.status = RefundStatus.PENDING;
        refund.requestedAt = requestedAt;

        return refund;
    }

    public boolean markProcessing(Instant processingAt) {
        if (status == RefundStatus.PROCESSING) {
            return false;
        }

        requireOpenStatus("mark processing");

        if (processingAt == null
                || processingAt.isBefore(requestedAt)) {
            throw new IllegalArgumentException(
                    "Refund processing time is invalid"
            );
        }

        status = RefundStatus.PROCESSING;
        this.processingAt = processingAt;
        return true;
    }

    public boolean markSucceeded(Instant completedAt) {
        if (status == RefundStatus.SUCCEEDED) {
            return false;
        }

        requireOpenStatus("mark succeeded");

        if (completedAt == null
                || completedAt.isBefore(requestedAt)) {
            throw new IllegalArgumentException(
                    "Refund completion time is invalid"
            );
        }

        status = RefundStatus.SUCCEEDED;
        this.completedAt = completedAt;
        manualReviewAt = null;
        manualReviewReason = null;
        return true;
    }

    public boolean markManualReview(
            String reason,
            Instant reviewedAt
    ) {
        if (status == RefundStatus.MANUAL_REVIEW) {
            return false;
        }

        requireOpenStatus("mark manual review");
        requireText(reason, "Manual review reason");

        if (reviewedAt == null
                || reviewedAt.isBefore(requestedAt)) {
            throw new IllegalArgumentException(
                    "Manual review time is invalid"
            );
        }

        status = RefundStatus.MANUAL_REVIEW;
        manualReviewAt = reviewedAt;
        manualReviewReason = reason;
        return true;
    }

    private void requireOpenStatus(String action) {
        if (!status.isOpen()) {
            throw new IllegalStateException(
                    "Cannot " + action
                            + " from Refund status " + status
            );
        }
    }

    private static void requirePositiveId(
            Long id,
            String fieldName
    ) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    fieldName + " must be greater than zero"
            );
        }
    }

    private static void requireText(
            String value,
            String fieldName
    ) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " is required"
            );
        }
    }
}