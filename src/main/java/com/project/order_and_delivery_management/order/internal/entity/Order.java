package com.project.order_and_delivery_management.order.internal.entity;

import com.project.order_and_delivery_management.core.constant.*;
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

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "orders")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@SQLDelete(sql = "UPDATE orders SET is_deleted = true WHERE id = ?")
@SQLRestriction("is_deleted = false")
public class Order extends BaseEntity {

    @Column(name = "order_code", nullable = false, unique = true, length = 50)
    String orderCode;

    @Column(name = "customer_id", nullable = false)
    Long customerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    OrderStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type", nullable = false, length = 50)
    OrderVehicleType vehicleType;

    @Enumerated(EnumType.STRING)
    @Column(name = "goods_type", nullable = false, length = 50)
    GoodsType goodsType;

    @Enumerated(EnumType.STRING)
    @Column(name = "goods_weight_tier", nullable = false, length = 50)
    GoodsWeightTier goodsWeightTier;

    @Column(name = "declared_goods_value", nullable = false)
    Long declaredGoodsValue;

    @Column(name = "goods_collection_amount", nullable = false)
    Long goodsCollectionAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 20)
    OrderPaymentMethod paymentMethod;

    @Column(name = "payment_due_at")
    Instant paymentDueAt;

    @Column(name = "package_quantity", nullable = false)
    int packageQuantity;

    @Column(name = "goods_description", length = 500)
    String goodsDescription;

    @Column(columnDefinition = "TEXT")
    String notes;

    @Column(name = "sender_name", nullable = false)
    String senderName;

    @Column(name = "sender_phone", nullable = false, length = 20)
    String senderPhone;

    @Column(name = "pickup_detail_address", nullable = false)
    String pickupDetailAddress;

    @Column(name = "pickup_map_address", nullable = false, columnDefinition = "TEXT")
    String pickupMapAddress;

    @Column(
            name = "pickup_province_code",
            nullable = false,
            length = BaseConstant.PROVINCE_CODE_LENGTH
    )
    String pickupProvinceCode;

    @Column(name = "pickup_latitude", nullable = false, precision = 10, scale = 8)
    BigDecimal pickupLatitude;

    @Column(name = "pickup_longitude", nullable = false, precision = 11, scale = 8)
    BigDecimal pickupLongitude;

    @Column(name = "receiver_name", nullable = false)
    String receiverName;

    @Column(name = "receiver_phone", nullable = false, length = 20)
    String receiverPhone;

    @Column(name = "delivery_detail_address", nullable = false)
    String deliveryDetailAddress;

    @Column(name = "delivery_map_address", nullable = false, columnDefinition = "TEXT")
    String deliveryMapAddress;

    @Column(
            name = "delivery_province_code",
            nullable = false,
            length = BaseConstant.PROVINCE_CODE_LENGTH
    )
    String deliveryProvinceCode;

    @Column(name = "delivery_latitude", nullable = false, precision = 10, scale = 8)
    BigDecimal deliveryLatitude;

    @Column(name = "delivery_longitude", nullable = false, precision = 11, scale = 8)
    BigDecimal deliveryLongitude;

    @Column(name = "distance_meters", nullable = false)
    long distanceMeters;

    @Column(name = "route_duration_seconds", nullable = false)
    long routeDurationSeconds;

    @Column(name = "pricing_rate_card_id")
    Long pricingRateCardId;

    @Column(
            name = "pricing_rate_card_code",
            length = BaseConstant.SHIPPING_RATE_CARD_CODE_MAX_LENGTH
    )
    String pricingRateCardCode;

    @Column(name = "pricing_rate_card_version")
    Long pricingRateCardVersion;

    @Column(name = "pricing_currency", length = 3)
    String pricingCurrency;

    @Column(name = "pricing_base_fee")
    Long pricingBaseFee;

    @Column(name = "pricing_distance_fee")
    Long pricingDistanceFee;

    @Column(name = "pricing_goods_surcharge")
    Long pricingGoodsSurcharge;

    @Column(name = "pricing_weight_surcharge")
    Long pricingWeightSurcharge;

    @Column(name = "gross_shipping_fee")
    Long grossShippingFee;

    @Column(name = "voucher_id")
    Long voucherId;

    @Column(
            name = "voucher_code",
            length = BaseConstant.VOUCHER_CODE_MAX_LENGTH
    )
    String voucherCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "voucher_discount_type", length = 30)
    VoucherDiscountType voucherDiscountType;

    @Column(name = "voucher_discount_value")
    Long voucherDiscountValue;

    @Column(name = "voucher_maximum_discount_amount")
    Long voucherMaximumDiscountAmount;

    @Column(name = "voucher_minimum_gross_shipping_fee")
    Long voucherMinimumGrossShippingFee;

    @Column(name = "shipping_discount_amount")
    Long shippingDiscountAmount;

    @Column(name = "payable_shipping_fee")
    Long payableShippingFee;

    @Column(name = "receiver_customer_id")
    Long receiverCustomerId;

    @Column(name = "cancelled_at")
    Instant cancelledAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "cancelled_by", length = 30)
    OrderCancelledBy cancelledBy;

    @Column(name = "cancelled_by_customer_id")
    Long cancelledByCustomerId;

    @Column(name = "cancellation_reason", length = 500)
    String cancellationReason;

    public void assignDisplayCode(String displayCode) {
        if (getId() == null) {
            throw new IllegalStateException(
                    "Order must be persisted before assigning display code"
            );
        }

        if (orderCode == null
                || !orderCode.startsWith(
                BaseConstant.ORDER_PROVISIONAL_CODE_PREFIX
        )) {
            throw new IllegalStateException(
                    "Order display code has already been assigned"
            );
        }

        if (displayCode == null || displayCode.isBlank()) {
            throw new IllegalArgumentException(
                    "Order display code must not be blank"
            );
        }

        this.orderCode = displayCode;
    }

    public void applyVoucherDiscount(
            Long voucherId,
            String voucherCode,
            VoucherDiscountType discountType,
            long discountValue,
            Long maximumDiscountAmount,
            long minimumGrossShippingFee,
            long discountAmount,
            long payableShippingFee
    ) {
        if (getId() == null) {
            throw new IllegalStateException(
                    "Order must be persisted before applying voucher"
            );
        }

        if (this.voucherId != null) {
            throw new IllegalStateException(
                    "Order already has a voucher"
            );
        }

        if (voucherId == null
                || voucherCode == null
                || voucherCode.isBlank()
                || discountType == null) {
            throw new IllegalArgumentException(
                    "Voucher snapshot is invalid"
            );
        }

        if (grossShippingFee == null
                || grossShippingFee < 0
                || discountAmount < 0
                || discountAmount > grossShippingFee) {
            throw new IllegalArgumentException(
                    "Shipping discount is invalid"
            );
        }

        long expectedPayable =
                grossShippingFee - discountAmount;

        if (payableShippingFee != expectedPayable
                || payableShippingFee < 0) {
            throw new IllegalArgumentException(
                    "Payable shipping fee is invalid"
            );
        }

        this.voucherId = voucherId;
        this.voucherCode = voucherCode;
        this.voucherDiscountType = discountType;
        this.voucherDiscountValue = discountValue;
        this.voucherMaximumDiscountAmount =
                maximumDiscountAmount;
        this.voucherMinimumGrossShippingFee =
                minimumGrossShippingFee;
        this.shippingDiscountAmount = discountAmount;
        this.payableShippingFee = payableShippingFee;
    }

    public boolean cancel(
            OrderCancelledBy cancelledBy,
            Long cancelledByCustomerId,
            String reason,
            Instant cancelledAt
    ) {
        if (status != OrderStatus.CREATED
                && status != OrderStatus.PENDING_PAYMENT) {
            return false;
        }

        if (cancelledBy == null
                || cancelledByCustomerId == null
                || cancelledByCustomerId <= 0
                || cancelledAt == null) {
            throw new IllegalArgumentException(
                    "Cancellation actor and time are required"
            );
        }

        status = OrderStatus.CANCELLED;
        this.cancelledBy = cancelledBy;
        this.cancelledByCustomerId = cancelledByCustomerId;
        cancellationReason = normalizeCancellationReason(reason);
        this.cancelledAt = cancelledAt;
        return true;
    }

    private String normalizeCancellationReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return null;
        }

        String normalized = reason.trim();

        if (normalized.length() > 500) {
            throw new IllegalArgumentException(
                    "Cancellation reason is too long"
            );
        }

        return normalized;
    }

    public void initializeOnlinePaymentWindow() {
        if (paymentMethod != OrderPaymentMethod.ONLINE) {
            return;
        }

        if (status != OrderStatus.PENDING_PAYMENT) {
            throw new IllegalStateException(
                    "ONLINE Order must be pending payment"
            );
        }

        if (getCreatedAt() == null) {
            throw new IllegalStateException(
                    "Order must be persisted before initializing payment window"
            );
        }

        Instant expectedDueAt = getCreatedAt()
                .plus(BaseConstant.ONLINE_PAYMENT_WINDOW);

        if (paymentDueAt != null
                && !paymentDueAt.equals(expectedDueAt)) {
            throw new IllegalStateException(
                    "Order payment window has already been initialized"
            );
        }

        paymentDueAt = expectedDueAt;
    }

    public boolean confirmOnlinePayment() {
        if (paymentMethod != OrderPaymentMethod.ONLINE) {
            throw new IllegalStateException(
                    "Only ONLINE Order can confirm online payment"
            );
        }

        if (status == OrderStatus.CREATED) {
            return false;
        }

        if (status != OrderStatus.PENDING_PAYMENT) {
            throw new IllegalStateException(
                    "Order cannot confirm online payment from status "
                            + status
            );
        }

        status = OrderStatus.CREATED;
        return true;
    }

    public boolean expireOnlinePayment(Instant expiredAt) {
        if (paymentMethod != OrderPaymentMethod.ONLINE
                || paymentDueAt == null) {
            throw new IllegalStateException(
                    "ONLINE Order payment window is invalid"
            );
        }

        if (expiredAt == null) {
            throw new IllegalArgumentException(
                    "Payment expiry time is required"
            );
        }

        /*
         * Order đã được thanh toán hoặc đã bị hủy không được transition lại.
         */
        if (status != OrderStatus.PENDING_PAYMENT) {
            return false;
        }

        if (expiredAt.isBefore(paymentDueAt)) {
            return false;
        }

        status = OrderStatus.CANCELLED;
        cancelledBy = OrderCancelledBy.SYSTEM;
        cancelledByCustomerId = null;
        cancellationReason = "Online payment window expired";
        cancelledAt = expiredAt;
        return true;
    }

}
