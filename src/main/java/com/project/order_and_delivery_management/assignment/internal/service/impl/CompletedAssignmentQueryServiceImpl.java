package com.project.order_and_delivery_management.assignment.internal.service.impl;

import com.project.order_and_delivery_management.assignment.api.dto.response.CompletedAssignmentSnapshot;
import com.project.order_and_delivery_management.assignment.api.service.CompletedAssignmentQueryService;
import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryAssignment;
import com.project.order_and_delivery_management.assignment.internal.mapper.DeliveryAssignmentMapper;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(
        propagation = Propagation.MANDATORY,
        readOnly = true
)
public class CompletedAssignmentQueryServiceImpl
        implements CompletedAssignmentQueryService {

    private final DeliveryAssignmentRepository assignmentRepository;
    private final DeliveryAssignmentMapper assignmentMapper;

    @Override
    public CompletedAssignmentSnapshot getCompletedAssignment(
            Long orderId
    ) {
        if (orderId == null || orderId <= 0) {
            throw new IllegalArgumentException(
                    "Order ID must be greater than zero"
            );
        }

        DeliveryAssignment assignment = assignmentRepository
                .findByOrderIdAndStatus(
                        orderId,
                        DeliveryAssignmentStatus.COMPLETED
                )
                .orElseThrow(() -> new IllegalStateException(
                        "Terminal Order has no completed Assignment"
                ));

        if (assignment.getEndedAt() == null) {
            throw new IllegalStateException(
                    "Completed Assignment has no completion time"
            );
        }

        return assignmentMapper.toCompletedAssignmentSnapshot(
                assignment
        );
    }
}