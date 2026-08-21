package com.project.order_and_delivery_management.order.internal.model;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.OrderStatus;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.Locale;

public record OrderQueryCriteria(
        OrderStatus status,
        String orderCode,
        Instant createdFrom,
        Instant createdTo,
        int page,
        int size
) {

    public static OrderQueryCriteria of(
            OrderStatus status,
            String orderCode,
            Instant createdFrom,
            Instant createdTo,
            int page,
            int size
    ) {
        validatePagination(page, size);
        validateCreatedRange(createdFrom, createdTo);

        return new OrderQueryCriteria(
                status,
                normalizeOrderCode(orderCode),
                createdFrom,
                createdTo,
                page,
                size
        );
    }

    public PageRequest pageRequest() {
        return PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")
                )
        );
    }

    private static void validatePagination(int page, int size) {
        if (page < 0
                || size < 1
                || size > BaseConstant.ORDER_MAX_PAGE_SIZE) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }

    private static void validateCreatedRange(
            Instant createdFrom,
            Instant createdTo
    ) {
        if (createdFrom != null
                && createdTo != null
                && !createdFrom.isBefore(createdTo)) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }

    private static String normalizeOrderCode(String orderCode) {
        if (orderCode == null || orderCode.isBlank()) {
            return null;
        }

        String normalized = orderCode
                .trim()
                .toUpperCase(Locale.ROOT);

        if (normalized.length()
                > BaseConstant.ORDER_CODE_MAX_LENGTH) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }

        return normalized;
    }
}