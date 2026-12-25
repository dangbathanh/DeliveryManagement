package com.project.delivery.voucher.api.dto.response;

import com.project.delivery.core.constant.VoucherDiscountType;

public record VoucherDiscountResponse(
        VoucherDiscountType type,
        long value,
        Long maxAmount
) {
}
