package com.project.order_and_delivery_management.assignment.internal.service.impl;

import com.project.order_and_delivery_management.assignment.api.dto.response.DeliveryTrackingAssignmentContext;
import com.project.order_and_delivery_management.assignment.api.service.DeliveryTrackingAssignmentQueryService;
import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryAssignment;
import com.project.order_and_delivery_management.assignment.internal.mapper.DeliveryTrackingAssignmentMapper;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentStatus;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DeliveryTrackingAssignmentQueryServiceImpl
        implements DeliveryTrackingAssignmentQueryService {

    private final DeliveryAssignmentRepository assignmentRepository;
    private final DeliveryTrackingAssignmentMapper assignmentMapper;

    @Override
    @Transactional(readOnly = true)
    public DeliveryTrackingAssignmentContext requireActiveForShipper(
            Long assignmentId,
            Long shipperId
    ) {
        validateId(assignmentId, "Assignment ID");
        validateId(shipperId, "Shipper ID");

        DeliveryAssignment assignment = assignmentRepository
                .findByIdAndShipperIdAndStatusIn(
                        assignmentId,
                        shipperId,
                        List.of(DeliveryAssignmentStatus.ACTIVE)
                )
                .orElseThrow(this::notFound);

        return assignmentMapper.toContext(assignment);
    }

    @Override
    @Transactional(readOnly = true)
    public DeliveryTrackingAssignmentContext requireActiveForOrder(
            Long orderId
    ) {
        validateId(orderId, "Order ID");

        DeliveryAssignment assignment = assignmentRepository
                .findByOrderIdAndStatus(
                        orderId,
                        DeliveryAssignmentStatus.ACTIVE
                )
                .orElseThrow(this::notFound);

        return assignmentMapper.toContext(assignment);
    }

    private BusinessException notFound() {
        return new BusinessException(
                HttpStatus.NOT_FOUND,
                ErrorCode.DELIVERY_ASSIGNMENT_NOT_FOUND
        );
    }

    private void validateId(Long id, String name) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    name + " must be greater than zero"
            );
        }
    }
}