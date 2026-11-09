package com.project.delivery.order.api.dto.response;

import com.project.delivery.assignment.api.dto.response.OrderMatchingView;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.core.constant.ShippingFeePayer;
import com.project.delivery.core.constant.ShippingFeePaymentMethod;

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