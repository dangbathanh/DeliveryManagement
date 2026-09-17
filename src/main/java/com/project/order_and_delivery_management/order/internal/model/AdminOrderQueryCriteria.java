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

public record AdminOrderQueryCriteria(
        OrderStatus status,
        String orderCode,
        Long customerId,
        Long receiverCustomerId,
        Instant createdFrom,
        Instant createdTo,
        int page,
        int size
) {

    public static AdminOrderQueryCriteria of(
            OrderStatus status,
            String orderCode,
            Long customerId,
            Long receiverCustomerId,
            Instant createdFrom,
            Instant createdTo,
            int page,
            int size
    ) {
        validateOptionalId(customerId);
        validateOptionalId(receiverCustomerId);
        validatePagination(page, size);
        validateCreatedRange(createdFrom, createdTo);

        return new AdminOrderQueryCriteria(
                status,
                normalizeOrderCode(orderCode),
                customerId,
                receiverCustomerId,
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

    private static void validateOptionalId(Long id) {
        if (id != null && id <= 0) {
            throw invalid();
        }
    }

    private static void validatePagination(int page, int size) {
        if (page < 0
                || size < 1
                || size > BaseConstant.ORDER_MAX_PAGE_SIZE) {
            throw invalid();
        }
    }

    private static void validateCreatedRange(
            Instant createdFrom,
            Instant createdTo
    ) {
        if (createdFrom != null
                && createdTo != null
                && !createdFrom.isBefore(createdTo)) {
            throw invalid();
        }
    }

    private static String normalizeOrderCode(String orderCode) {
        if (orderCode == null || orderCode.isBlank()) {
            return null;
        }

        String normalized = orderCode
                .trim()
                .toUpperCase(Locale.ROOT);

        if (normalized.length() > BaseConstant.ORDER_CODE_MAX_LENGTH) {
            throw invalid();
        }

        return normalized;
    }

    private static BusinessException invalid() {
        return new BusinessException(
                HttpStatus.BAD_REQUEST,
                ErrorCode.VALIDATE_ERROR
        );
    }
}