package com.project.delivery.payment.internal.dto.response;

public record PayosCreatePaymentData(
        Long orderCode,
        Long amount,
        String currency,
        String paymentLinkId,
        String status,
        String checkoutUrl
) {
}