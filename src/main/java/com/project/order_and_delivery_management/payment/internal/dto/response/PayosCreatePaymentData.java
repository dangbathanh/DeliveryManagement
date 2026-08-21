package com.project.order_and_delivery_management.payment.internal.dto.response;

public record PayosCreatePaymentData(
        Long orderCode,
        Long amount,
        String currency,
        String paymentLinkId,
        String status,
        String checkoutUrl
) {
}