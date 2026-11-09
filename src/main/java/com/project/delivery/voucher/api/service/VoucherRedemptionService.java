package com.project.delivery.voucher.api.service;

import com.project.delivery.voucher.api.dto.request.RedeemVoucherRequest;
import com.project.delivery.voucher.api.dto.response.VoucherRedemptionResult;

public interface VoucherRedemptionService {

    VoucherRedemptionResult redeem(RedeemVoucherRequest request);

    void releaseByOrderId(Long orderId, Long customerId);
}