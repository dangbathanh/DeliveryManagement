package com.project.delivery.order.api.dto.response;

import com.project.delivery.core.constant.DeliveryFailureReason;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.core.constant.ShippingFeePayer;
import com.project.delivery.core.constant.ShippingFeePaymentMethod;

import java.math.BigDecimal;
import java.time.Instant;

public record AssignmentOrderStateSnapshot(
        Long orderId,
        String orderCode,
        Long customerId,
        Long receiverCustomerId,
        OrderStatus status,
        BigDecimal pickupLatitude,
        BigDecimal pickupLongitude,
        Instant pickedUpAt,
        Instant deliveryStartedAt,
        Instant deliveredAt,
        DeliveryFailureReason deliveryFailureReason,
        String deliveryFailureNote,
        Instant returnStartedAt,
        Instant returnedAt,
        ShippingFeePayer shippingFeePayer,
        ShippingFeePaymentMethod shippingFeePaymentMethod,
        Long grossShippingFee,
        Long shippingDiscountAmount,
        Long payableShippingFee,
        Long returnFeeAmount,
        Integer returnFeeRatePercent,
        ShippingFeePayer returnFeePayer,
        String currency
) {
}