package com.project.order_and_delivery_management.voucher.api.service;

import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.voucher.api.dto.response.AvailableVoucherResponse;

public interface CustomerVoucherService {

    PagedData<AvailableVoucherResponse> getAvailableVouchers(
            Long customerId,
            long grossShippingFee,
            int page,
            int size
    );
}