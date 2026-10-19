package com.project.order_and_delivery_management.payment.internal.entity;

import com.project.order_and_delivery_management.core.constant.WalletTopUpStatus;
import com.project.order_and_delivery_management.core.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;

@Entity
@Table(name = "wallet_top_ups")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@SQLDelete(sql = "UPDATE wallet_top_ups SET is_deleted = true WHERE id = ?")
@SQLRestriction("is_deleted = false")
public class WalletTopUp extends BaseEntity {

    @Column(name = "shipper_id", nullable = false)
    Long shipperId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    WalletTopUpStatus status;

    @Column(nullable = false)
    Long amount;

    @Column(nullable = false, length = 3)
    String currency;

    @Column(
            name = "request_idempotency_key",
            nullable = false,
            length = 100
    )
    String requestIdempotencyKey;

    @Column(name = "paid_at")
    Instant paidAt;

    public boolean markPaid(Instant paidAt) {
        if (status == WalletTopUpStatus.PAID) {
            return false;
        }

        if (status != WalletTopUpStatus.PENDING) {
            throw new IllegalStateException(
                    "Wallet top-up cannot be paid from status " + status
            );
        }

        if (paidAt == null) {
            throw new IllegalArgumentException(
                    "Wallet top-up paid time is required"
            );
        }

        status = WalletTopUpStatus.PAID;
        this.paidAt = paidAt;
        return true;
    }
}