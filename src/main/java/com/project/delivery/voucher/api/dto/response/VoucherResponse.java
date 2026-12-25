package com.project.delivery.voucher.api.dto.response;

import com.project.delivery.core.constant.VoucherStatus;

import java.time.Instant;

public record VoucherResponse(
        Long id,
        String code,
        String name,
        String description,
        VoucherStatus status,
        VoucherDiscountResponse discount,
        long minimumShippingFee,
        VoucherUsageLimitResponse usageLimit,
        long redeemedCount,
        Instant startsAt,
        Instant endsAt,
        Instant activatedAt,
        Instant disabledAt,
        Long lockVersion,
        Instant createdAt,
        Instant updatedAt
) {
}