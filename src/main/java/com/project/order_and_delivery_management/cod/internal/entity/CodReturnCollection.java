package com.project.order_and_delivery_management.cod.internal.entity;

import com.project.order_and_delivery_management.core.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "cod_return_collections")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@SQLRestriction("is_deleted = false")
public class CodReturnCollection extends BaseEntity {

    @Column(name = "return_receivable_id", nullable = false)
    private Long returnReceivableId;
    @Column(name = "order_id", nullable = false)
    private Long orderId;
    @Column(name = "assignment_id", nullable = false)
    private Long assignmentId;
    @Column(name = "shipper_id", nullable = false)
    private Long shipperId;
    @Column(name = "advance_recovery_amount", nullable = false)
    private Long advanceRecoveryAmount;
    @Column(name = "outbound_shipping_fee_amount", nullable = false)
    private Long outboundShippingFeeAmount;
    @Column(name = "return_fee_amount", nullable = false)
    private Long returnFeeAmount;
    @Column(name = "total_amount", nullable = false)
    private Long totalAmount;
    @Column(nullable = false, length = 3)
    private String currency;
    @Column(name = "collected_at", nullable = false)
    private Instant collectedAt;

    public static CodReturnCollection create(
            CodReturnReceivable obligation, Instant collectedAt
    ) {
        obligation.requireValid();
        if (obligation.getId() == null || obligation.getTotalAmount() <= 0
                || obligation.getCompletedAt() != null || collectedAt == null
                || collectedAt.isBefore(obligation.getStartedAt())) {
            throw new IllegalStateException("Return collection cannot be created");
        }

        CodReturnCollection result = new CodReturnCollection();
        result.returnReceivableId = obligation.getId();
        result.orderId = obligation.getOrderId();
        result.assignmentId = obligation.getAssignmentId();
        result.shipperId = obligation.getShipperId();
        result.advanceRecoveryAmount = obligation.getAdvanceRecoveryAmount();
        result.outboundShippingFeeAmount = obligation.getOutboundShippingFeeAmount();
        result.returnFeeAmount = obligation.getReturnFeeAmount();
        result.totalAmount = obligation.getTotalAmount();
        result.currency = obligation.getCurrency();
        result.collectedAt = collectedAt;
        return result;
    }

    public void requireSameObligation(CodReturnReceivable obligation) {
        requireSameIdentity(obligation);
        requireSameAmounts(obligation);
        requireSameCurrency(obligation);
        requireValidCollectionTime(obligation.getStartedAt());
    }

    private void requireSameIdentity(CodReturnReceivable obligation) {
        boolean matches = Objects.equals(returnReceivableId, obligation.getId())
                && Objects.equals(orderId, obligation.getOrderId())
                && Objects.equals(assignmentId, obligation.getAssignmentId())
                && Objects.equals(shipperId, obligation.getShipperId());
        if (!matches) {
            throw new IllegalStateException(
                    "Return collection identity does not match its obligation");
        }
    }

    private void requireSameAmounts(CodReturnReceivable obligation) {
        boolean matches = Objects.equals(advanceRecoveryAmount, obligation.getAdvanceRecoveryAmount())
                && Objects.equals(outboundShippingFeeAmount, obligation.getOutboundShippingFeeAmount())
                && Objects.equals(returnFeeAmount, obligation.getReturnFeeAmount())
                && Objects.equals(totalAmount, obligation.getTotalAmount());
        if (!matches || totalAmount == null || totalAmount <= 0) {
            throw new IllegalStateException(
                    "Return collection amounts do not match its obligation");
        }
    }

    private void requireSameCurrency(CodReturnReceivable obligation) {
        if (!Objects.equals(currency, obligation.getCurrency())) {
            throw new IllegalStateException(
                    "Return collection currency does not match its obligation");
        }
    }

    private void requireValidCollectionTime(Instant returnStartedAt) {
        if (collectedAt == null) {
            throw new IllegalStateException("Return collection time is required");
        }
        if (collectedAt.isBefore(returnStartedAt)) {
            throw new IllegalStateException("Return collection cannot precede return start");
        }
    }
}
