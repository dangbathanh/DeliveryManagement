package com.project.order_and_delivery_management.voucher.api.service;

import com.project.order_and_delivery_management.core.constant.VoucherStatus;
import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.voucher.api.dto.request.UpsertVoucherRequest;
import com.project.order_and_delivery_management.voucher.api.dto.response.VoucherResponse;

public interface AdminVoucherService {

    PagedData<VoucherResponse> getVouchers(
            VoucherStatus status,
            int page,
            int size
    );

    VoucherResponse getVoucher(Long voucherId);

    VoucherResponse createVoucher(
            Long adminId,
            UpsertVoucherRequest request
    );

    VoucherResponse updateVoucher(
            Long voucherId,
            Long adminId,
            UpsertVoucherRequest request
    );

    VoucherResponse activateVoucher(
            Long voucherId,
            Long adminId
    );

    VoucherResponse disableVoucher(
            Long voucherId,
            Long adminId
    );
}