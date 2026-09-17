package com.project.order_and_delivery_management.order.internal.entity;

import com.project.order_and_delivery_management.core.constant.*;
import com.project.order_and_delivery_management.core.entity.BaseEntity;
import com.project.order_and_delivery_management.core.exception.BusinessException;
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
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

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
    @Column(name = "shipping_fee_payer", nullable = false, length = 20)
    ShippingFeePayer shippingFeePayer;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "shipping_fee_payment_method",
            nullable = false,
            length = 20
    )
    ShippingFeePaymentMethod shippingFeePaymentMethod;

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

    @Column(name = "return_fee_amount")
    Long returnFeeAmount;

    @Column(name = "return_fee_rate_percent")
    Integer returnFeeRatePercent;

    @Enumerated(EnumType.STRING)
    @Column(name = "return_fee_payer", length = 20)
    ShippingFeePayer returnFeePayer;

    @Column(name = "receiver_customer_id")
    Long receiverCustomerId;

    @Column(name = "picked_up_at")
    Instant pickedUpAt;

    @Column(name = "delivery_started_at")
    Instant deliveryStartedAt;

    @Column(name = "delivered_at")
    Instant deliveredAt;

    @Column(name = "cancelled_at")
    Instant cancelledAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "cancelled_by", length = 30)
    OrderCancelledBy cancelledBy;

    @Column(name = "cancelled_by_customer_id")
    Long cancelledByCustomerId;

    @Column(name = "cancellation_reason", length = 500)
    String cancellationReason;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_failure_reason", length = 40)
    DeliveryFailureReason deliveryFailureReason;

    @Column(
            name = "delivery_failure_note",
            length = BaseConstant.DELIVERY_FAILURE_NOTE_MAX_LENGTH
    )
    String deliveryFailureNote;

    @Column(name = "return_started_at")
    Instant returnStartedAt;

    @Column(name = "returned_at")
    Instant returnedAt;

    @Column(name = "delivery_verified_at")
    Instant deliveryVerifiedAt;

    @Column(name = "delivery_verified_by_customer_id")
    Long deliveryVerifiedByCustomerId;

    @Column(name = "return_verified_at")
    Instant returnVerifiedAt;

    @Column(name = "return_verified_by_customer_id")
    Long returnVerifiedByCustomerId;

    public boolean markPickedUp(Instant pickedUpAt) {
        if (status == OrderStatus.PICKED_UP) {
            return false;
        }

        if (status != OrderStatus.ASSIGNED) {
            throw new IllegalStateException(
                    "Order cannot be picked up from status " + status
            );
        }

        if (pickedUpAt == null) {
            throw new IllegalArgumentException(
                    "Order pickup time is required"
            );
        }

        status = OrderStatus.PICKED_UP;
        this.pickedUpAt = pickedUpAt;
        return true;
    }

    public long calculateExpectedAdvanceAmount() {
        requireExpectedCashFlowSnapshot();
        return goodsCollectionAmount;
    }

    public long calculateExpectedSenderCollectionAmount() {
        requireExpectedCashFlowSnapshot();

        return shippingFeePayer == ShippingFeePayer.SENDER
                && shippingFeePaymentMethod
                == ShippingFeePaymentMethod.CASH
                ? payableShippingFee
                : 0L;
    }

    public long calculateExpectedReceiverCollectionAmount() {
        requireExpectedCashFlowSnapshot();

        return shippingFeePayer == ShippingFeePayer.RECEIVER
                ? Math.addExact(
                goodsCollectionAmount,
                payableShippingFee
        )
                : goodsCollectionAmount;
    }

    public long calculateExpectedShipperShippingFeeAmount() {
        requireExpectedCashFlowSnapshot();
        return grossShippingFee;
    }

    public long calculateExpectedPlatformShippingSubsidyAmount() {
        requireExpectedCashFlowSnapshot();
        return shippingDiscountAmount;
    }

    private void requireExpectedCashFlowSnapshot() {
        if (goodsCollectionAmount == null
                || shippingFeePayer == null
                || shippingFeePaymentMethod == null
                || grossShippingFee == null
                || shippingDiscountAmount == null
                || payableShippingFee == null) {
            throw new IllegalStateException(
                    "Order expected cash-flow snapshot is incomplete"
            );
        }
    }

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

    public boolean assign() {
        if (status == OrderStatus.ASSIGNED) {
            return false;
        }

        if (status != OrderStatus.CREATED) {
            throw new IllegalStateException(
                    "Order cannot be assigned from status "
                            + status
            );
        }

        status = OrderStatus.ASSIGNED;
        return true;
    }

    public boolean releaseForReassignment() {
        if (status == OrderStatus.CREATED) {
            return false;
        }

        if (status != OrderStatus.ASSIGNED) {
            throw new IllegalStateException(
                    "Order cannot be released for reassignment from status "
                            + status
            );
        }

        status = OrderStatus.CREATED;
        return true;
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

    public void requireOnlineShippingFeePayment() {
        if (shippingFeePaymentMethod
                != ShippingFeePaymentMethod.ONLINE) {
            throw new IllegalStateException(
                    "Order does not use ONLINE shipping fee payment"
            );
        }

        if (payableShippingFee == null
                || payableShippingFee <= 0) {
            throw new IllegalStateException(
                    "Positive payable shipping fee is required"
            );
        }

        if (status == OrderStatus.PENDING_PAYMENT) {
            return;
        }

        if (status != OrderStatus.CREATED) {
            throw new IllegalStateException(
                    "Order cannot require online payment from status "
                            + status
            );
        }

        if (getCreatedAt() == null) {
            throw new IllegalStateException(
                    "Order must be persisted before opening payment window"
            );
        }

        status = OrderStatus.PENDING_PAYMENT;
        paymentDueAt = getCreatedAt()
                .plus(BaseConstant.ONLINE_PAYMENT_WINDOW);
    }

    public boolean confirmOnlinePayment() {
        if (shippingFeePaymentMethod != ShippingFeePaymentMethod.ONLINE) {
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
        if (shippingFeePaymentMethod != ShippingFeePaymentMethod.ONLINE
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

    public boolean startDelivery(Instant deliveryStartedAt) {
        if (status == OrderStatus.IN_DELIVERY
                || status == OrderStatus.DELIVERED
                || status == OrderStatus.RETURNING
                || status == OrderStatus.RETURNED) {
            return false;
        }

        if (status != OrderStatus.PICKED_UP) {
            throw new IllegalStateException(
                    "Order cannot start delivery from status " + status
            );
        }

        if (deliveryStartedAt == null) {
            throw new IllegalArgumentException(
                    "Order delivery start time is required"
            );
        }

        if (pickedUpAt == null) {
            throw new IllegalStateException(
                    "Order cannot start delivery without pickup time"
            );
        }

        if (deliveryStartedAt.isBefore(pickedUpAt)) {
            throw new IllegalArgumentException(
                    "Order delivery cannot start before pickup"
            );
        }

        status = OrderStatus.IN_DELIVERY;
        this.deliveryStartedAt = deliveryStartedAt;
        return true;
    }

    public boolean markDelivered(Instant deliveredAt) {
        if (status == OrderStatus.DELIVERED) {
            return false;
        }

        if (status != OrderStatus.IN_DELIVERY) {
            throw new IllegalStateException(
                    "Order cannot be delivered from status " + status
            );
        }

        if (deliveredAt == null) {
            throw new IllegalArgumentException(
                    "Order delivery completion time is required"
            );
        }

        if (deliveryStartedAt == null) {
            throw new IllegalStateException(
                    "Order cannot be delivered without delivery start time"
            );
        }

        if (deliveredAt.isBefore(deliveryStartedAt)) {
            throw new IllegalArgumentException(
                    "Order delivery completion cannot precede delivery start"
            );
        }

        status = OrderStatus.DELIVERED;
        this.deliveredAt = deliveredAt;
        return true;
    }

    public boolean startReturn(
            DeliveryFailureReason reason,
            String note,
            Instant startedAt
    ) {
        if (reason == null) {
            throw new IllegalArgumentException("Delivery failure reason is required");
        }

        String normalizedNote = normalizeDeliveryFailureNote(note);

        if (status == OrderStatus.RETURNING || status == OrderStatus.RETURNED) {
            requireSameDeliveryFailure(reason, normalizedNote);
            return false;
        }

        if (status != OrderStatus.IN_DELIVERY) {
            throw new IllegalStateException(
                    "Order cannot start return from status " + status);
        }

        requireReturnPricing();

        if (deliveryStartedAt == null || deliveredAt != null) {
            throw new IllegalStateException("Order delivery lifecycle is inconsistent");
        }

        if (returnStartedAt != null || returnedAt != null) {
            throw new IllegalStateException("Order already contains return timestamps");
        }

        if (startedAt == null || startedAt.isBefore(deliveryStartedAt)) {
            throw new IllegalArgumentException(
                    "Return start cannot precede delivery start");
        }

        deliveryFailureReason = reason;
        deliveryFailureNote = normalizedNote;
        returnStartedAt = startedAt;
        status = OrderStatus.RETURNING;
        return true;
    }

    public boolean markReturned(Instant completedAt) {
        if (status == OrderStatus.RETURNED) {
            return false;
        }

        if (status != OrderStatus.RETURNING) {
            throw new IllegalStateException(
                    "Order cannot complete return from status " + status);
        }

        if (returnStartedAt == null || deliveryFailureReason == null) {
            throw new IllegalStateException("Returning Order is missing return metadata");
        }

        if (deliveredAt != null || returnedAt != null) {
            throw new IllegalStateException("Returning Order has completion metadata");
        }

        if (completedAt == null || completedAt.isBefore(returnStartedAt)) {
            throw new IllegalArgumentException(
                    "Return completion cannot precede return start");
        }

        returnedAt = completedAt;
        status = OrderStatus.RETURNED;
        return true;
    }

    private void requireReturnPricing() {
        boolean missing = returnFeeAmount == null
                || returnFeeRatePercent == null
                || returnFeePayer == null;

        if (missing) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.ORDER_RETURN_PRICING_MISSING);
        }

        if (returnFeeAmount < 0 || returnFeeRatePercent < 0) {
            throw new IllegalStateException("Order return pricing is invalid");
        }

        if (returnFeePayer != ShippingFeePayer.SENDER) {
            throw new IllegalStateException("Order return payer must be Sender");
        }

        if (!BaseConstant.VND_CURRENCY.equals(pricingCurrency)) {
            throw new IllegalStateException("Order return currency is invalid");
        }
    }

    private void requireSameDeliveryFailure(
            DeliveryFailureReason reason,
            String note
    ) {
        boolean matches = deliveryFailureReason == reason
                && Objects.equals(deliveryFailureNote, note);

        if (!matches) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.DELIVERY_FAILURE_REPLAY_MISMATCH);
        }
    }

    private static String normalizeDeliveryFailureNote(String note) {
        if (note == null || note.isBlank()) {
            return null;
        }

        String normalized = note.trim();

        if (normalized.length() > BaseConstant.DELIVERY_FAILURE_NOTE_MAX_LENGTH) {
            throw new IllegalArgumentException("Delivery failure note is too long");
        }

        return normalized;
    }

    public boolean confirmDeliveryReceived(
            Long verifierCustomerId,
            Instant verifiedAt
    ) {
        requireVerificationActor(verifierCustomerId);

        if (status != OrderStatus.DELIVERED || deliveredAt == null) {
            throw new IllegalStateException(
                    "Only a delivered Order can be verified"
            );
        }

        if (deliveryVerifiedAt != null) {
            if (!Objects.equals(
                    deliveryVerifiedByCustomerId,
                    verifierCustomerId
            )) {
                throw new IllegalStateException(
                        "Delivery verification actor is inconsistent"
                );
            }

            return false;
        }

        if (deliveryVerifiedByCustomerId != null) {
            throw new IllegalStateException(
                    "Delivery verification metadata is inconsistent"
            );
        }

        requireVerificationTime(verifiedAt, deliveredAt);

        deliveryVerifiedAt = verifiedAt;
        deliveryVerifiedByCustomerId = verifierCustomerId;
        return true;
    }

    public boolean confirmReturnReceived(
            Long verifierCustomerId,
            Instant verifiedAt
    ) {
        requireVerificationActor(verifierCustomerId);

        if (status != OrderStatus.RETURNED || returnedAt == null) {
            throw new IllegalStateException(
                    "Only a returned Order can be verified"
            );
        }

        if (returnVerifiedAt != null) {
            if (!Objects.equals(
                    returnVerifiedByCustomerId,
                    verifierCustomerId
            )) {
                throw new IllegalStateException(
                        "Return verification actor is inconsistent"
                );
            }

            return false;
        }

        if (returnVerifiedByCustomerId != null) {
            throw new IllegalStateException(
                    "Return verification metadata is inconsistent"
            );
        }

        requireVerificationTime(verifiedAt, returnedAt);

        returnVerifiedAt = verifiedAt;
        returnVerifiedByCustomerId = verifierCustomerId;
        return true;
    }

    private void requireVerificationActor(Long verifierCustomerId) {
        if (verifierCustomerId == null || verifierCustomerId <= 0) {
            throw new IllegalArgumentException(
                    "Verification actor ID must be greater than zero"
            );
        }
    }

    private void requireVerificationTime(
            Instant verifiedAt,
            Instant completedAt
    ) {
        if (verifiedAt == null) {
            throw new IllegalArgumentException(
                    "Verification time is required"
            );
        }

        if (verifiedAt.isBefore(completedAt)) {
            throw new IllegalArgumentException(
                    "Verification cannot precede completion"
            );
        }
    }

}
