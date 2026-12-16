package com.project.delivery.order.api.dto.response;

import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.assignment.api.dto.response.OrderMatchingView;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.core.constant.ShippingFeePayer;
import com.project.delivery.core.constant.ShippingFeePaymentMethod;

import java.time.Instant;

public record AdminOrderSummaryResponse(
        Long id,
        String orderCode,
        Long customerId,
        OrderStatus status,
        DeliveryServiceType serviceType,

        String senderName,
        String receiverName,

        ShippingFeePayer shippingFeePayer,
        ShippingFeePaymentMethod shippingFeePaymentMethod,
        String pricingCurrency,
        Long grossShippingFee,
        Long shippingDiscountAmount,
        Long payableShippingFee,

        Instant createdAt,
        Instant updatedAt,

        OrderMatchingView matching
) {
}