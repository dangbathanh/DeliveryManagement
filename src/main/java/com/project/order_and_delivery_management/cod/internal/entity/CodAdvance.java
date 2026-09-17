package com.project.order_and_delivery_management.cod.internal.entity;

import com.project.order_and_delivery_management.core.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "cod_advances")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@FieldDefaults(level = AccessLevel.PRIVATE)
@SQLRestriction("is_deleted = false")
public class CodAdvance extends BaseEntity {

    @Column(name = "receivable_id", nullable = false)
    Long receivableId;

    @Column(name = "order_id", nullable = false)
    Long orderId;

    @Column(name = "assignment_id", nullable = false)
    Long assignmentId;

    @Column(name = "shipper_id", nullable = false)
    Long shipperId;

    @Column(nullable = false)
    Long amount;

    @Column(nullable = false, length = 3)
    String currency;

    @Column(name = "advanced_at", nullable = false)
    Instant advancedAt;

    public static CodAdvance create(
            Long receivableId,
            Long orderId,
            Long assignmentId,
            Long shipperId,
            Long amount,
            String currency,
            Instant advancedAt
    ) {
        requireId(receivableId, "Receivable ID");
        requireId(orderId, "Order ID");
        requireId(assignmentId, "Assignment ID");
        requireId(shipperId, "Shipper ID");

        if (amount == null || amount <= 0) {
            throw new IllegalArgumentException(
                    "COD advance amount must be greater than zero"
            );
        }

        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException(
                    "COD advance currency is required"
            );
        }

        if (advancedAt == null) {
            throw new IllegalArgumentException(
                    "COD advance time is required"
            );
        }

        CodAdvance advance = new CodAdvance();
        advance.receivableId = receivableId;
        advance.orderId = orderId;
        advance.assignmentId = assignmentId;
        advance.shipperId = shipperId;
        advance.amount = amount;
        advance.currency = currency;
        advance.advancedAt = advancedAt;
        return advance;
    }

    public void requireSamePickup(
            Long receivableId,
            Long assignmentId,
            Long shipperId,
            Long amount,
            String currency
    ) {
        boolean matches =
                Objects.equals(this.receivableId, receivableId)
                        && Objects.equals(
                        this.assignmentId,
                        assignmentId
                )
                        && Objects.equals(
                        this.shipperId,
                        shipperId
                )
                        && Objects.equals(this.amount, amount)
                        && Objects.equals(this.currency, currency);

        if (!matches) {
            throw new IllegalStateException(
                    "Existing COD advance does not match pickup"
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