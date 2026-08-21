package com.project.order_and_delivery_management.voucher.api.dto.response;

import com.project.order_and_delivery_management.core.constant.VoucherDiscountType;

import java.time.Instant;

public record AvailableVoucherResponse(
        Long id,
        String code,
        String name,
        String description,
        VoucherDiscountType discountType,
        long discountValue,
        Long maximumDiscountAmount,
        long minimumGrossShippingFee,
        Instant startsAt,
        Instant endsAt,
        long estimatedDiscountAmount,
        long estimatedPayableShippingFee
) {
}