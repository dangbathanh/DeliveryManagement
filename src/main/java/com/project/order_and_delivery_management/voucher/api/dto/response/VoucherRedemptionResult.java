package com.project.order_and_delivery_management.voucher.api.dto.response;

import com.project.order_and_delivery_management.core.constant.VoucherDiscountType;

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