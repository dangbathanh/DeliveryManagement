package com.project.order_and_delivery_management.payment.internal.dto.response;

public record PayosApiResponse<T>(
        String code,
        String desc,
        T data,
        String signature
) {
}