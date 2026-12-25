package com.project.delivery.voucher.api.dto.response;

public record VoucherUsageLimitResponse(
        long total,
        int perCustomer
) {
}
