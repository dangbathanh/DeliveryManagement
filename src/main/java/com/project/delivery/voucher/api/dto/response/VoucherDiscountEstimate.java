package com.project.delivery.voucher.api.dto.response;

public record VoucherDiscountEstimate(
        String voucherCode,
        long discountAmount,
        long payableShippingFee
) {
}