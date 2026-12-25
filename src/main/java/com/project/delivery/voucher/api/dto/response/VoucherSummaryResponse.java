package com.project.delivery.voucher.api.dto.response;

import com.project.delivery.core.constant.VoucherStatus;

import java.time.Instant;

public record VoucherSummaryResponse(
        Long id,
        String code,
        String name,
        VoucherStatus status,
        VoucherDiscountResponse discount,
        long redeemedCount,
        long totalUsageLimit,
        Instant startsAt,
        Instant endsAt
) {
}
