package com.project.delivery.voucher.api.dto.response;

import com.project.delivery.core.constant.VoucherDiscountType;

public record VoucherRedemptionResult(
        Long voucherId,
        String voucherCode,
        VoucherDiscountType discountType,
        long discountValue,
        Long maximumDiscountAmount,
        long minimumGrossShippingFee,
        long discountAmount,
        long payableShippingFee
) {
}