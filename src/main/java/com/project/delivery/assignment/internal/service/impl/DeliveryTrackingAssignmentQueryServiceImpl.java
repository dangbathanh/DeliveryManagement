package com.project.delivery.assignment.internal.service.impl;

import com.project.delivery.assignment.api.dto.response.DeliveryTrackingAssignmentContext;
import com.project.delivery.assignment.api.service.DeliveryTrackingAssignmentQueryService;
import com.project.delivery.assignment.internal.entity.DeliveryAssignment;
import com.project.delivery.assignment.internal.mapper.DeliveryTrackingAssignmentMapper;
import com.project.delivery.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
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