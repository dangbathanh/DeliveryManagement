package com.project.order_and_delivery_management.payment.api.dto.response;

public record PayosRedirectResponse(
        String callbackType,
        String providerCode,
        String providerPaymentLinkId,
        Boolean cancelled,
        String providerStatus,
        Long paymentAttemptId
) {
}