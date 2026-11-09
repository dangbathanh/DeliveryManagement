package com.project.delivery.voucher.api.dto.response;

import com.project.delivery.core.constant.VoucherDiscountType;
import com.project.delivery.core.constant.VoucherStatus;

import java.time.Instant;

public record VoucherResponse(
        Long id,
        String code,
        String name,
        String description,
        VoucherStatus status,
        VoucherDiscountType discountType,
        long discountValue,
        Long maximumDiscountAmount,
        long minimumGrossShippingFee,
        long totalUsageLimit,
        int perCustomerUsageLimit,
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