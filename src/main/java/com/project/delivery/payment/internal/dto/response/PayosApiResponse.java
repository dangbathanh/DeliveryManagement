package com.project.delivery.payment.internal.dto.response;

public record PayosApiResponse<T>(
        String code,
        String desc,
        T data,
        String signature
) {
}