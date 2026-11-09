package com.project.delivery.assignment.internal.model;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;

public record AdminOrderAssignmentQueryCriteria(
        Long orderId,
        int page,
        int size
) {

    public static AdminOrderAssignmentQueryCriteria of(
            Long orderId,
            int page,
            int size
    ) {
        if (orderId == null
                || orderId <= 0
                || page < 0
                || size < 1
                || size > BaseConstant.ASSIGNMENT_MAX_PAGE_SIZE) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }

        return new AdminOrderAssignmentQueryCriteria(
                orderId,
                page,
                size
        );
    }

    public PageRequest pageRequest() {
        return PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.asc("assignedAt"),
                        Sort.Order.asc("id")
                )
        );
    }
}