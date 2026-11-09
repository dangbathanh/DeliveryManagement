package com.project.delivery.assignment.internal.model;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;

import java.time.Instant;

public record ShipperAssignmentHistoryCriteria(
        Long shipperId,
        DeliveryAssignmentStatus status,
        Instant endedFrom,
        Instant endedTo,
        int page,
        int size
) {

    public static ShipperAssignmentHistoryCriteria of(
            Long shipperId,
            DeliveryAssignmentStatus status,
            Instant endedFrom,
            Instant endedTo,
            int page,
            int size
    ) {
        if (shipperId == null || shipperId <= 0) {
            throw new IllegalArgumentException(
                    "Shipper ID must be greater than zero"
            );
        }

        if (status == DeliveryAssignmentStatus.ACTIVE) {
            throw invalid();
        }

        if (endedFrom != null
                && endedTo != null
                && !endedFrom.isBefore(endedTo)) {
            throw invalid();
        }

        if (page < 0
                || size < 1
                || size > BaseConstant.ASSIGNMENT_MAX_PAGE_SIZE) {
            throw invalid();
        }

        return new ShipperAssignmentHistoryCriteria(
                shipperId,
                status,
                endedFrom,
                endedTo,
                page,
                size
        );
    }

    public PageRequest pageRequest() {
        return PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("endedAt"),
                        Sort.Order.desc("id")
                )
        );
    }

    private static BusinessException invalid() {
        return new BusinessException(
                HttpStatus.BAD_REQUEST,
                ErrorCode.VALIDATE_ERROR
        );
    }
}