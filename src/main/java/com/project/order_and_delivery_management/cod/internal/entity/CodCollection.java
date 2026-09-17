package com.project.order_and_delivery_management.cod.internal.entity;

import com.project.order_and_delivery_management.core.constant.CodCollectionPayer;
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
import java.util.Objects;

@Entity
@Table(name = "cod_collections")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@SQLRestriction("is_deleted = false")
public class CodCollection extends BaseEntity {

    @Column(name = "receivable_id", nullable = false)
    private Long receivableId;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "assignment_id", nullable = false)
    private Long assignmentId;

    @Column(name = "shipper_id", nullable = false)
    private Long shipperId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CodCollectionPayer payer;

    @Column(nullable = false)
    private Long amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "collected_at", nullable = false)
    private Instant collectedAt;

    public static CodCollection create(
            Long receivableId,
            Long orderId,
            Long assignmentId,
            Long shipperId,
            CodCollectionPayer payer,
            Long amount,
            String currency,
            Instant collectedAt
    ) {
        requireId(receivableId, "Receivable ID");
        requireId(orderId, "Order ID");
        requireId(assignmentId, "Assignment ID");
        requireId(shipperId, "Shipper ID");

        if (payer == null) {
            throw new IllegalArgumentException("COD collection payer is required");
        }
        if (amount == null || amount <= 0) {
            throw new IllegalArgumentException(
                    "COD collection amount must be greater than zero"
            );
        }
        if (!"VND".equals(currency)) {
            throw new IllegalArgumentException("COD collection currency must be VND");
        }
        if (collectedAt == null) {
            throw new IllegalArgumentException("COD collection time is required");
        }

        CodCollection collection = new CodCollection();
        collection.receivableId = receivableId;
        collection.orderId = orderId;
        collection.assignmentId = assignmentId;
        collection.shipperId = shipperId;
        collection.payer = payer;
        collection.amount = amount;
        collection.currency = currency;
        collection.collectedAt = collectedAt;
        return collection;
    }

    public void requireSameCollection(
            Long receivableId,
            Long orderId,
            Long assignmentId,
            Long shipperId,
            CodCollectionPayer payer,
            Long amount,
            String currency
    ) {
        boolean matches =
                Objects.equals(this.receivableId, receivableId)
                        && Objects.equals(this.orderId, orderId)
                        && Objects.equals(this.assignmentId, assignmentId)
                        && Objects.equals(this.shipperId, shipperId)
                        && this.payer == payer
                        && Objects.equals(this.amount, amount)
                        && Objects.equals(this.currency, currency);

        if (!matches) {
            throw new IllegalStateException(
                    "Existing COD collection does not match the expected collection"
            );
        }
    }

    private static void requireId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    fieldName + " must be greater than zero"
            );
        }
    }
}