package com.project.order_and_delivery_management.voucher.api.service;

import com.project.order_and_delivery_management.voucher.api.dto.request.RedeemVoucherRequest;
import com.project.order_and_delivery_management.voucher.api.dto.response.VoucherRedemptionResult;

public interface VoucherRedemptionService {

    VoucherRedemptionResult redeem(RedeemVoucherRequest request);

    void releaseByOrderId(Long orderId, Long customerId);
}