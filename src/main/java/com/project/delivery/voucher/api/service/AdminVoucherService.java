package com.project.delivery.voucher.api.service;

import com.project.delivery.core.constant.VoucherStatus;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.voucher.api.dto.request.CreateVoucherRequest;
import com.project.delivery.voucher.api.dto.request.UpdateVoucherRequest;
import com.project.delivery.voucher.api.dto.response.VoucherResponse;
import com.project.delivery.voucher.api.dto.response.VoucherSummaryResponse;

public interface AdminVoucherService {

    PagedData<VoucherSummaryResponse> getVouchers(
            VoucherStatus status,
            int page,
            int size
    );

    VoucherResponse getVoucher(Long voucherId);

    VoucherResponse createVoucher(
            Long adminId,
            CreateVoucherRequest request
    );

    VoucherResponse updateVoucher(
            Long voucherId,
            Long adminId,
            UpdateVoucherRequest request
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