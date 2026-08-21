package com.project.order_and_delivery_management.voucher.internal.entity;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.VoucherDiscountType;
import com.project.order_and_delivery_management.core.constant.VoucherStatus;
import com.project.order_and_delivery_management.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;
import java.util.Locale;

@Entity
@Table(name = "vouchers")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@FieldDefaults(level = AccessLevel.PRIVATE)
@SQLRestriction("is_deleted = false")
public class Voucher extends BaseEntity {

    @Column(nullable = false, unique = true,
            length = BaseConstant.VOUCHER_CODE_MAX_LENGTH)
    String code;

    @Column(nullable = false, length = BaseConstant.VOUCHER_NAME_MAX_LENGTH)
    String name;

    @Column(length = BaseConstant.VOUCHER_DESCRIPTION_MAX_LENGTH)
    String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    VoucherStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", nullable = false, length = 30)
    VoucherDiscountType discountType;

    @Column(name = "discount_value", nullable = false)
    long discountValue;

    @Column(name = "maximum_discount_amount")
    Long maximumDiscountAmount;

    @Column(name = "minimum_gross_shipping_fee", nullable = false)
    long minimumGrossShippingFee;

    @Column(name = "total_usage_limit", nullable = false)
    long totalUsageLimit;

    @Column(name = "per_customer_usage_limit", nullable = false)
    int perCustomerUsageLimit;

    @Column(name = "redeemed_count", nullable = false)
    long redeemedCount;

    @Column(name = "starts_at", nullable = false)
    Instant startsAt;

    @Column(name = "ends_at", nullable = false)
    Instant endsAt;

    @Column(name = "activated_at")
    Instant activatedAt;

    @Column(name = "disabled_at")
    Instant disabledAt;

    @Version
    @Column(name = "lock_version", nullable = false)
    Long lockVersion;

    public static Voucher createDraft(
            String code,
            String name,
            String description,
            VoucherDiscountType discountType,
            long discountValue,
            Long maximumDiscountAmount,
            long minimumGrossShippingFee,
            long totalUsageLimit,
            int perCustomerUsageLimit,
            Instant startsAt,
            Instant endsAt
    ) {
        validateDefinition(
                code,
                name,
                discountType,
                discountValue,
                maximumDiscountAmount,
                minimumGrossShippingFee,
                totalUsageLimit,
                perCustomerUsageLimit,
                startsAt,
                endsAt
        );

        Voucher voucher = new Voucher();
        voucher.applyDefinition(
                code,
                name,
                description,
                discountType,
                discountValue,
                maximumDiscountAmount,
                minimumGrossShippingFee,
                totalUsageLimit,
                perCustomerUsageLimit,
                startsAt,
                endsAt
        );
        voucher.status = VoucherStatus.DRAFT;
        voucher.redeemedCount = 0L;
        return voucher;
    }

    public void updateDraft(
            String code,
            String name,
            String description,
            VoucherDiscountType discountType,
            long discountValue,
            Long maximumDiscountAmount,
            long minimumGrossShippingFee,
            long totalUsageLimit,
            int perCustomerUsageLimit,
            Instant startsAt,
            Instant endsAt
    ) {
        ensureDraft();

        validateDefinition(
                code,
                name,
                discountType,
                discountValue,
                maximumDiscountAmount,
                minimumGrossShippingFee,
                totalUsageLimit,
                perCustomerUsageLimit,
                startsAt,
                endsAt
        );

        applyDefinition(
                code,
                name,
                description,
                discountType,
                discountValue,
                maximumDiscountAmount,
                minimumGrossShippingFee,
                totalUsageLimit,
                perCustomerUsageLimit,
                startsAt,
                endsAt
        );
    }

    public void activate(Instant now) {
        ensureDraft();

        if (!now.isBefore(endsAt)) {
            throw new IllegalStateException(
                    "Expired voucher cannot be activated"
            );
        }

        status = VoucherStatus.ACTIVE;
        activatedAt = now;
        disabledAt = null;
    }

    public void disable(Instant now) {
        if (status != VoucherStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Only active voucher can be disabled"
            );
        }

        status = VoucherStatus.DISABLED;
        disabledAt = now;
    }

    public boolean isAvailableAt(Instant now) {
        return status == VoucherStatus.ACTIVE
                && !now.isBefore(startsAt)
                && now.isBefore(endsAt);
    }

    public boolean hasGlobalQuota() {
        return redeemedCount < totalUsageLimit;
    }

    public long recordRedemption(Instant now, long grossShippingFee) {
        if (!isAvailableAt(now)) {
            throw new IllegalStateException("Voucher is not available");
        }

        if (grossShippingFee < minimumGrossShippingFee) {
            throw new IllegalArgumentException(
                    "Gross shipping fee does not meet minimum requirement"
            );
        }

        if (!hasGlobalQuota()) {
            throw new IllegalStateException("Voucher usage limit reached");
        }

        long discountAmount = calculateDiscount(grossShippingFee);
        redeemedCount = Math.addExact(redeemedCount, 1L);
        return discountAmount;
    }

    public long calculateDiscount(long grossShippingFee) {
        if (grossShippingFee < 0) {
            throw new IllegalArgumentException(
                    "Gross shipping fee must not be negative"
            );
        }

        long calculatedDiscount;

        if (discountType == VoucherDiscountType.FIXED_AMOUNT) {
            calculatedDiscount = discountValue;
        } else {
            calculatedDiscount = Math.multiplyExact(
                    grossShippingFee,
                    discountValue
            ) / BaseConstant.VOUCHER_PERCENTAGE_MAX;

            calculatedDiscount = Math.min(
                    calculatedDiscount,
                    maximumDiscountAmount
            );
        }

        return Math.min(calculatedDiscount, grossShippingFee);
    }

    private void applyDefinition(
            String code,
            String name,
            String description,
            VoucherDiscountType discountType,
            long discountValue,
            Long maximumDiscountAmount,
            long minimumGrossShippingFee,
            long totalUsageLimit,
            int perCustomerUsageLimit,
            Instant startsAt,
            Instant endsAt
    ) {
        this.code = normalizeCode(code);
        this.name = name.trim();
        this.description = normalizeDescription(description);
        this.discountType = discountType;
        this.discountValue = discountValue;
        this.maximumDiscountAmount = maximumDiscountAmount;
        this.minimumGrossShippingFee = minimumGrossShippingFee;
        this.totalUsageLimit = totalUsageLimit;
        this.perCustomerUsageLimit = perCustomerUsageLimit;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
    }

    private void ensureDraft() {
        if (status != VoucherStatus.DRAFT) {
            throw new IllegalStateException(
                    "Only draft voucher can be updated"
            );
        }
    }

    private static void validateDefinition(
            String code,
            String name,
            VoucherDiscountType discountType,
            long discountValue,
            Long maximumDiscountAmount,
            long minimumGrossShippingFee,
            long totalUsageLimit,
            int perCustomerUsageLimit,
            Instant startsAt,
            Instant endsAt
    ) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Voucher code is required");
        }

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Voucher name is required");
        }

        if (discountType == null || discountValue <= 0) {
            throw new IllegalArgumentException(
                    "Voucher discount configuration is invalid"
            );
        }

        if (discountType == VoucherDiscountType.PERCENTAGE) {
            if (discountValue > BaseConstant.VOUCHER_PERCENTAGE_MAX
                    || maximumDiscountAmount == null
                    || maximumDiscountAmount <= 0) {
                throw new IllegalArgumentException(
                        "Percentage discount configuration is invalid"
                );
            }
        } else if (maximumDiscountAmount != null) {
            throw new IllegalArgumentException(
                    "Fixed discount must not have maximum discount amount"
            );
        }

        if (minimumGrossShippingFee < 0
                || totalUsageLimit <= 0
                || perCustomerUsageLimit <= 0
                || perCustomerUsageLimit > totalUsageLimit) {
            throw new IllegalArgumentException(
                    "Voucher usage configuration is invalid"
            );
        }

        if (startsAt == null
                || endsAt == null
                || !startsAt.isBefore(endsAt)) {
            throw new IllegalArgumentException(
                    "Voucher effective period is invalid"
            );
        }
    }

    private static String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private static String normalizeDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        return description.trim();
    }

    public void releaseRedemption() {
        if (redeemedCount <= 0) {
            throw new IllegalStateException(
                    "Voucher redeemed count cannot become negative"
            );
        }

        redeemedCount = Math.subtractExact(redeemedCount, 1L);
    }
}