package com.project.delivery.voucher.api.service;

import com.project.delivery.core.model.PagedData;
import com.project.delivery.voucher.api.dto.response.AvailableVoucherResponse;

public interface CustomerVoucherService {

    PagedData<AvailableVoucherResponse> getAvailableVouchers(
            Long customerId,
            long grossShippingFee,
            int page,
            int size
    );
}