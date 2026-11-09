package com.project.delivery.payment.internal.dto.request;

public record PayosCancelPaymentRequest(
        String cancellationReason
) {
}