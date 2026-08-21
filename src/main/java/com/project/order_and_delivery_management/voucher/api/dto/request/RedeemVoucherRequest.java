package com.project.order_and_delivery_management.voucher.api.dto.request;

public record RedeemVoucherRequest(
        Long customerId,
        Long orderId,
        String voucherCode,
        long grossShippingFee
) {
}