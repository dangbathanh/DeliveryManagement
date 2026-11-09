package com.project.delivery.voucher.internal.service.impl;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.voucher.api.dto.response.AvailableVoucherResponse;
import com.project.delivery.voucher.api.service.CustomerVoucherService;
import com.project.delivery.voucher.internal.mapper.VoucherMapper;
import com.project.delivery.voucher.internal.repository.VoucherRepository;
import com.project.delivery.voucher.internal.repository.projection.AvailableVoucherProjection;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class CustomerVoucherServiceImpl
        implements CustomerVoucherService {

    private final VoucherRepository voucherRepository;
    private final VoucherMapper voucherMapper;

    @Override
    @Transactional(readOnly = true)
    public PagedData<AvailableVoucherResponse> getAvailableVouchers(
            Long customerId,
            long grossShippingFee,
            int page,
            int size
    ) {
        validateCustomerId(customerId);
        validateGrossShippingFee(grossShippingFee);
        validatePagination(page, size);

        PageRequest pageRequest = PageRequest.of(page, size);

        Page<AvailableVoucherProjection> vouchers =
                voucherRepository.findAvailableForCustomer(
                        customerId,
                        grossShippingFee,
                        Instant.now(),
                        pageRequest
                );

        return PagedData.<AvailableVoucherResponse>builder()
                .page(vouchers.getNumber())
                .size(vouchers.getSize())
                .totalElements(vouchers.getTotalElements())
                .totalPages(vouchers.getTotalPages())
                .content(
                        voucherMapper.toAvailableResponses(
                                vouchers.getContent(),
                                grossShippingFee
                        )
                )
                .build();
    }

    private void validateCustomerId(Long customerId) {
        if (customerId == null || customerId <= 0) {
            throw new IllegalArgumentException(
                    "Customer ID must be greater than zero"
            );
        }
    }

    private void validateGrossShippingFee(
            long grossShippingFee
    ) {
        if (grossShippingFee < 0
                || grossShippingFee
                > BaseConstant.SHIPPING_MAX_AMOUNT_VND) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }

    private void validatePagination(int page, int size) {
        if (page < 0
                || size < 1
                || size > BaseConstant.VOUCHER_MAX_PAGE_SIZE) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }
}