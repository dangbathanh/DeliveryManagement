package com.project.order_and_delivery_management.payment.internal.dto.request;

import java.util.Map;

public record PayosWebhookRequest(
        String code,
        String desc,
        Boolean success,
        Map<String, Object> data,
        String signature
) {
}