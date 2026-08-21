package com.project.order_and_delivery_management.voucher.internal.repository.projection;

import com.project.order_and_delivery_management.voucher.internal.entity.Voucher;

public record AvailableVoucherProjection(
        Voucher voucher,
        Long discountScore
) {

    private static final long SCORE_SCALE = 100L;

    public long estimatedDiscountAmount() {
        return discountScore / SCORE_SCALE;
    }
}