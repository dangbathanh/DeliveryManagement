package com.project.order_and_delivery_management.assignment.internal.service.impl;

import com.project.order_and_delivery_management.assignment.api.dto.request.AdminManualAssignmentRequest;
import com.project.order_and_delivery_management.assignment.api.dto.response.AdminManualAssignmentResponse;
import com.project.order_and_delivery_management.assignment.api.service.AdminAssignmentService;
import com.project.order_and_delivery_management.assignment.internal.mapper.DeliveryAssignmentMapper;
import com.project.order_and_delivery_management.assignment.internal.model.AdminManualAssignmentResult;
import com.project.order_and_delivery_management.assignment.internal.service.AdminManualAssignmentTransactionalService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AdminAssignmentServiceImpl
        implements AdminAssignmentService {

    private final AdminManualAssignmentTransactionalService
            transactionalService;
    private final DeliveryAssignmentMapper assignmentMapper;

    @Override
    public AdminManualAssignmentResponse assignManually(
            Long orderId,
            AdminManualAssignmentRequest request
    ) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "Manual Assignment request is required"
            );
        }

        AdminManualAssignmentResult result =
                transactionalService.assign(
                        orderId,
                        request.shipperId(),
                        request.reason()
                );

        return assignmentMapper.toAdminManualResponse(
                result.assignment(),
                result.changed()
        );
    }
}