package com.project.order_and_delivery_management.order.api.dto.response;

import com.project.order_and_delivery_management.assignment.api.dto.response.OrderMatchingView;
import com.project.order_and_delivery_management.core.constant.OrderStatus;
import com.project.order_and_delivery_management.core.constant.ShippingFeePayer;
import com.project.order_and_delivery_management.core.constant.ShippingFeePaymentMethod;

import java.time.Instant;

public record AdminOrderSummaryResponse(
        Long id,
        String orderCode,
        Long customerId,
        Long receiverCustomerId,
        OrderStatus status,

        String senderName,
        String receiverName,
        String pickupProvinceCode,
        String deliveryProvinceCode,

        ShippingFeePayer shippingFeePayer,
        ShippingFeePaymentMethod shippingFeePaymentMethod,
        String pricingCurrency,
        Long grossShippingFee,
        Long shippingDiscountAmount,
        Long payableShippingFee,

        Instant createdAt,
        Instant updatedAt,

        OrderMatchingView matching,
        OrderOutcomeVerificationResponse outcomeVerification
) {
}