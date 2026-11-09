package com.project.delivery.payout.internal.dto.response;

public record PayosPayoutApiResponse<T>(
        String code,
        String desc,
        T data
) {
}