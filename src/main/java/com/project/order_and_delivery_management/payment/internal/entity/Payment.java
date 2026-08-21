package com.project.order_and_delivery_management.payment.internal.entity;

import com.project.order_and_delivery_management.core.constant.PaymentStatus;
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
@Table(name = "payments")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@SQLDelete(sql = "UPDATE payments SET is_deleted = true WHERE id = ?")
@SQLRestriction("is_deleted = false")
public class Payment extends BaseEntity {

    @Column(name = "order_id", nullable = false)
    Long orderId;

    @Column(name = "owner_customer_id", nullable = false)
    Long ownerCustomerId;

    @Column(name = "payer_customer_id", nullable = false)
    Long payerCustomerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    PaymentStatus status;

    @Column(name = "goods_amount", nullable = false)
    Long goodsAmount;

    @Column(name = "shipping_amount", nullable = false)
    Long shippingAmount;

    @Column(name = "total_amount", nullable = false)
    Long totalAmount;

    @Column(nullable = false, length = 3)
    String currency;

    @Column(name = "paid_at")
    Instant paidAt;

    public boolean markPaid(Instant paidAt) {
        if (status == PaymentStatus.PAID) {
            return false;
        }

        if (status != PaymentStatus.PENDING) {
            throw new IllegalStateException(
                    "Payment cannot be paid from status " + status
            );
        }

        if (paidAt == null) {
            throw new IllegalArgumentException(
                    "Payment paid time is required"
            );
        }

        status = PaymentStatus.PAID;
        this.paidAt = paidAt;
        return true;
    }
}