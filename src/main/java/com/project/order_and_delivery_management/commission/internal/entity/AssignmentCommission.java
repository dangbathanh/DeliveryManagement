package com.project.order_and_delivery_management.commission.internal.entity;

import com.project.order_and_delivery_management.core.constant.AssignmentCommissionStatus;
import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "assignment_commissions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@SQLRestriction("is_deleted = false")
public class AssignmentCommission extends BaseEntity {

    @Column(name = "assignment_id", nullable = false)
    private Long assignmentId;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "shipper_id", nullable = false)
    private Long shipperId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AssignmentCommissionStatus status;

    @Column(name = "commission_base_amount", nullable = false)
    private Long commissionBaseAmount;

    @Column(name = "commission_rate_percent", nullable = false)
    private Integer commissionRatePercent;

    @Column(name = "commission_amount", nullable = false)
    private Long commissionAmount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "held_at", nullable = false)
    private Instant heldAt;

    @Column(name = "captured_at")
    private Instant capturedAt;

    @Column(name = "released_at")
    private Instant releasedAt;

    public static AssignmentCommission create(
            Long assignmentId,
            Long orderId,
            Long shipperId,
            Long commissionBaseAmount,
            Integer commissionRatePercent,
            Long commissionAmount,
            String currency,
            Instant heldAt
    ) {
        AssignmentCommission result = new AssignmentCommission();
        result.assignmentId = assignmentId;
        result.orderId = orderId;
        result.shipperId = shipperId;
        result.status = AssignmentCommissionStatus.HELD;
        result.commissionBaseAmount = commissionBaseAmount;
        result.commissionRatePercent = commissionRatePercent;
        result.commissionAmount = commissionAmount;
        result.currency = currency;
        result.heldAt = heldAt;
        result.requireValid();
        return result;
    }

    public void requireSameHold(
            Long assignmentId,
            Long orderId,
            Long shipperId,
            Long commissionBaseAmount,
            Integer commissionRatePercent,
            Long commissionAmount,
            String currency,
            Instant heldAt
    ) {
        boolean matches =
                Objects.equals(this.assignmentId, assignmentId)
                        && Objects.equals(this.orderId, orderId)
                        && Objects.equals(this.shipperId, shipperId)
                        && Objects.equals(
                        this.commissionBaseAmount,
                        commissionBaseAmount
                )
                        && Objects.equals(
                        this.commissionRatePercent,
                        commissionRatePercent
                )
                        && Objects.equals(
                        this.commissionAmount,
                        commissionAmount
                )
                        && Objects.equals(this.currency, currency)
                        && Objects.equals(this.heldAt, heldAt);

        if (!matches) {
            throw new IllegalStateException(
                    "Assignment commission hold replay does not match stored obligation"
            );
        }
    }

    public void requireRouting(
            Long assignmentId,
            Long orderId,
            Long shipperId
    ) {
        boolean matches =
                Objects.equals(this.assignmentId, assignmentId)
                        && Objects.equals(this.orderId, orderId)
                        && Objects.equals(this.shipperId, shipperId);

        if (!matches) {
            throw new IllegalStateException(
                    "Assignment commission routing is inconsistent"
            );
        }
    }

    public boolean capture(Instant capturedAt) {
        requireValid();

        if (status == AssignmentCommissionStatus.CAPTURED) {
            if (!Objects.equals(this.capturedAt, capturedAt)) {
                throw new IllegalStateException(
                        "Assignment commission capture replay time does not match"
                );
            }
            return false;
        }

        if (status != AssignmentCommissionStatus.HELD) {
            throw new IllegalStateException(
                    "Released assignment commission cannot be captured"
            );
        }

        requireSettlementTime(capturedAt);
        status = AssignmentCommissionStatus.CAPTURED;
        this.capturedAt = capturedAt;
        return true;
    }

    public boolean release(Instant releasedAt) {
        requireValid();

        if (status == AssignmentCommissionStatus.RELEASED) {
            if (!Objects.equals(this.releasedAt, releasedAt)) {
                throw new IllegalStateException(
                        "Assignment commission release replay time does not match"
                );
            }
            return false;
        }

        if (status != AssignmentCommissionStatus.HELD) {
            throw new IllegalStateException(
                    "Captured assignment commission cannot be released"
            );
        }

        requireSettlementTime(releasedAt);
        status = AssignmentCommissionStatus.RELEASED;
        this.releasedAt = releasedAt;
        return true;
    }

    public void requireValid() {
        requirePositiveId(assignmentId, "Assignment ID");
        requirePositiveId(orderId, "Order ID");
        requirePositiveId(shipperId, "Shipper ID");

        if (commissionBaseAmount == null || commissionBaseAmount <= 0) {
            throw new IllegalStateException(
                    "Commission base amount must be positive"
            );
        }

        if (commissionRatePercent == null
                || commissionRatePercent <= 0
                || commissionRatePercent > BaseConstant.PERCENT_DENOMINATOR) {
            throw new IllegalStateException(
                    "Commission rate percent is invalid"
            );
        }

        if (commissionAmount == null || commissionAmount <= 0) {
            throw new IllegalStateException(
                    "Commission amount must be positive"
            );
        }

        if (!BaseConstant.VND_CURRENCY.equals(currency)) {
            throw new IllegalStateException(
                    "Assignment commission currency must be VND"
            );
        }

        if (status == null || heldAt == null) {
            throw new IllegalStateException(
                    "Assignment commission lifecycle is incomplete"
            );
        }

        requireStatusTimestamps();
    }

    private void requireStatusTimestamps() {
        switch (status) {
            case HELD -> {
                if (capturedAt != null || releasedAt != null) {
                    throw new IllegalStateException(
                            "Held commission contains settlement time"
                    );
                }
            }
            case CAPTURED -> {
                if (capturedAt == null || releasedAt != null) {
                    throw new IllegalStateException(
                            "Captured commission lifecycle is inconsistent"
                    );
                }
                requireSettlementTime(capturedAt);
            }
            case RELEASED -> {
                if (releasedAt == null || capturedAt != null) {
                    throw new IllegalStateException(
                            "Released commission lifecycle is inconsistent"
                    );
                }
                requireSettlementTime(releasedAt);
            }
        }
    }

    private void requireSettlementTime(Instant occurredAt) {
        if (occurredAt == null || occurredAt.isBefore(heldAt)) {
            throw new IllegalArgumentException(
                    "Commission settlement cannot precede hold"
            );
        }
    }

    private static void requirePositiveId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new IllegalStateException(
                    fieldName + " must be greater than zero"
            );
        }
    }
}