package com.project.order_and_delivery_management.cod.internal.entity;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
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
@Table(name = "cod_return_receivables")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@SQLRestriction("is_deleted = false")
public class CodReturnReceivable extends BaseEntity {

    @Column(name = "receivable_id", nullable = false)
    private Long receivableId;
    @Column(name = "order_id", nullable = false)
    private Long orderId;
    @Column(name = "assignment_id", nullable = false)
    private Long assignmentId;
    @Column(name = "shipper_id", nullable = false)
    private Long shipperId;
    @Column(name = "advance_id")
    private Long advanceId;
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
    @Column(name = "started_at", nullable = false)
    private Instant startedAt;
    @Column(name = "completed_at")
    private Instant completedAt;

    public static CodReturnReceivable create(
            Long receivableId, Long orderId, Long assignmentId, Long shipperId,
            Long advanceId, long advanceRecoveryAmount, long outboundShippingFeeAmount,
            long returnFeeAmount, String currency, Instant startedAt
    ) {
        CodReturnReceivable result = new CodReturnReceivable();
        result.receivableId = receivableId;
        result.orderId = orderId;
        result.assignmentId = assignmentId;
        result.shipperId = shipperId;
        result.advanceId = advanceId;
        result.advanceRecoveryAmount = advanceRecoveryAmount;
        result.outboundShippingFeeAmount = outboundShippingFeeAmount;
        result.returnFeeAmount = returnFeeAmount;
        result.totalAmount = Math.addExact(
                Math.addExact(advanceRecoveryAmount, outboundShippingFeeAmount), returnFeeAmount);
        result.currency = currency;
        result.startedAt = startedAt;
        result.requireValid();
        return result;
    }

    public void complete(Instant completedAt) {
        requireValid();
        if (this.completedAt != null) {
            throw new IllegalStateException("Return obligation is already completed");
        }
        if (completedAt == null || completedAt.isBefore(startedAt)) {
            throw new IllegalArgumentException("Return completion cannot precede return start");
        }
        this.completedAt = completedAt;
    }

    public void requireValid() {
        requireValidIdentity();
        requireValidAmounts();
        requireValidAdvanceReference();
        requireValidCurrency();
        requireValidTimestamps();
    }

    private void requireValidIdentity() {
        requireId(receivableId, "Receivable ID");
        requireId(orderId, "Order ID");
        requireId(assignmentId, "Assignment ID");
        requireId(shipperId, "Shipper ID");
    }

    private void requireValidAmounts() {
        if (advanceRecoveryAmount == null || outboundShippingFeeAmount == null
                || returnFeeAmount == null || totalAmount == null) {
            throw new IllegalStateException("Return obligation amounts are required");
        }
        if (advanceRecoveryAmount < 0 || outboundShippingFeeAmount < 0 || returnFeeAmount < 0) {
            throw new IllegalStateException("Return obligation amounts must not be negative");
        }
        long expectedTotal = Math.addExact(
                Math.addExact(advanceRecoveryAmount, outboundShippingFeeAmount), returnFeeAmount);
        if (totalAmount != expectedTotal) {
            throw new IllegalStateException(
                    "Return obligation total does not match its components");
        }
    }

    private void requireValidAdvanceReference() {
        if (advanceRecoveryAmount == 0) {
            if (advanceId != null) {
                throw new IllegalStateException(
                        "Zero advance recovery must not reference an advance");
            }
            return;
        }
        requireId(advanceId, "Advance ID");
    }

    private void requireValidCurrency() {
        if (!BaseConstant.VND_CURRENCY.equals(currency)) {
            throw new IllegalStateException("Return obligation currency must be VND");
        }
    }

    private void requireValidTimestamps() {
        if (startedAt == null) {
            throw new IllegalStateException("Return start time is required");
        }
        if (completedAt != null && completedAt.isBefore(startedAt)) {
            throw new IllegalStateException("Return completion cannot precede return start");
        }
    }

    private static void requireId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new IllegalStateException(fieldName + " must be greater than zero");
        }
    }

    public void requireAssignment(Long orderId, Long assignmentId, Long shipperId) {
        boolean matches = Objects.equals(this.orderId, orderId)
                && Objects.equals(this.assignmentId, assignmentId)
                && Objects.equals(this.shipperId, shipperId);
        if (!matches) {
            throw new IllegalStateException(
                    "Return obligation does not match Assignment routing");
        }
    }
}
