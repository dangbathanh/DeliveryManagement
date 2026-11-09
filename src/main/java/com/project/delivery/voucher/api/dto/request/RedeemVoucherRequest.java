package com.project.delivery.voucher.api.dto.request;

public record RedeemVoucherRequest(
        Long customerId,
        Long orderId,
        String voucherCode,
        long grossShippingFee
) {
}