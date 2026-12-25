package com.project.delivery.voucher.api.dto.response;

import java.time.Instant;

public record AvailableVoucherResponse(
        Long id,
        String code,
        String name,
        String description,
        VoucherDiscountResponse discount,
        long minimumShippingFee,
        Instant startsAt,
        Instant endsAt,
        long estimatedDiscountAmount,
        long estimatedPayableShippingFee
) {
}