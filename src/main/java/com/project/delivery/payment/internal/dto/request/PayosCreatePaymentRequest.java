package com.project.delivery.payment.internal.dto.request;

public record PayosCreatePaymentRequest(
        Long orderCode,
        Long amount,
        String description,
        String cancelUrl,
        String returnUrl,
        Long expiredAt,
        String signature
) {
}