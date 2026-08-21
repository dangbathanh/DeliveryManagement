package com.project.order_and_delivery_management.voucher.internal.entity;

import com.project.order_and_delivery_management.core.constant.VoucherRedemptionReleaseReason;
import com.project.order_and_delivery_management.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;

@Entity
@Table(name = "voucher_redemptions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@FieldDefaults(level = AccessLevel.PRIVATE)
@SQLRestriction("is_deleted = false")
public class VoucherRedemption extends BaseEntity {

    @Column(name = "voucher_id", nullable = false)
    Long voucherId;

    @Column(name = "customer_id", nullable = false)
    Long customerId;

    @Column(name = "order_id", nullable = false, unique = true)
    Long orderId;

    @Column(name = "gross_shipping_fee", nullable = false)
    long grossShippingFee;

    @Column(name = "discount_amount", nullable = false)
    long discountAmount;

    @Column(name = "payable_shipping_fee", nullable = false)
    long payableShippingFee;

    @Column(name = "redeemed_at", nullable = false)
    Instant redeemedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "release_reason", length = 50)
    VoucherRedemptionReleaseReason releaseReason;

    @Column(name = "released_at")
    Instant releasedAt;

    public boolean release(
            VoucherRedemptionReleaseReason reason,
            Instant now
    ) {
        if (releasedAt != null) {
            return false;
        }

        if (reason == null || now == null) {
            throw new IllegalArgumentException(
                    "Release reason and time are required"
            );
        }

        releaseReason = reason;
        releasedAt = now;
        return true;
    }

    public static VoucherRedemption create(
            Voucher voucher,
            Long customerId,
            Long orderId,
            long grossShippingFee,
            long discountAmount,
            Instant redeemedAt
    ) {
        if (voucher == null || voucher.getId() == null) {
            throw new IllegalArgumentException(
                    "Persisted voucher is required"
            );
        }

        if (customerId == null || orderId == null) {
            throw new IllegalArgumentException(
                    "Customer and order are required"
            );
        }

        if (grossShippingFee < 0
                || discountAmount < 0
                || discountAmount > grossShippingFee) {
            throw new IllegalArgumentException(
                    "Redemption amounts are invalid"
            );
        }

        VoucherRedemption redemption = new VoucherRedemption();
        redemption.voucherId = voucher.getId();
        redemption.customerId = customerId;
        redemption.orderId = orderId;
        redemption.grossShippingFee = grossShippingFee;
        redemption.discountAmount = discountAmount;
        redemption.payableShippingFee =
                grossShippingFee - discountAmount;
        redemption.redeemedAt = redeemedAt;
        return redemption;
    }
}