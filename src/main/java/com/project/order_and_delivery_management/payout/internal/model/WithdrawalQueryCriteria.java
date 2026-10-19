package com.project.order_and_delivery_management.payout.internal.model;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;

public record WithdrawalQueryCriteria(
        Long shipperId,
        int page,
        int size
) {

    public static WithdrawalQueryCriteria of(
            Long shipperId,
            int page,
            int size
    ) {
        if (shipperId == null || shipperId <= 0) {
            throw new IllegalArgumentException(
                    "Shipper ID must be greater than zero"
            );
        }

        if (page < 0
                || size < 1
                || size > BaseConstant.WITHDRAWAL_MAX_PAGE_SIZE) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }

        return new WithdrawalQueryCriteria(
                shipperId,
                page,
                size
        );
    }

    public PageRequest pageRequest() {
        return PageRequest.of(page, size);
    }
}