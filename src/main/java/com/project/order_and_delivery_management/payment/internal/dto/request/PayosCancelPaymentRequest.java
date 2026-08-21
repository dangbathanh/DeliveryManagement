package com.project.order_and_delivery_management.payment.internal.dto.request;

public record PayosCancelPaymentRequest(
        String cancellationReason
) {
}