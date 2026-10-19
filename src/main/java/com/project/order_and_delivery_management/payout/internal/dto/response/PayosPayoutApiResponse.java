package com.project.order_and_delivery_management.payout.internal.dto.response;

public record PayosPayoutApiResponse<T>(
        String code,
        String desc,
        T data
) {
}