package com.project.order_and_delivery_management.assignment.internal.service.impl;

import com.project.order_and_delivery_management.assignment.api.dto.response.AdminOrderAssignmentResponse;
import com.project.order_and_delivery_management.assignment.api.service.AdminAssignmentQueryService;
import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryAssignment;
import com.project.order_and_delivery_management.assignment.internal.mapper.DeliveryAssignmentMapper;
import com.project.order_and_delivery_management.assignment.internal.model.AdminOrderAssignmentQueryCriteria;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperPublicSummary;
import com.project.order_and_delivery_management.user.api.service.ShipperPublicQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminAssignmentQueryServiceImpl
        implements AdminAssignmentQueryService {

    private final DeliveryAssignmentRepository assignmentRepository;
    private final ShipperPublicQueryService shipperPublicQueryService;
    private final DeliveryAssignmentMapper assignmentMapper;

    @Override
    @Transactional(readOnly = true)
    public PagedData<AdminOrderAssignmentResponse> getOrderAssignments(
            Long orderId,
            int page,
            int size
    ) {
        AdminOrderAssignmentQueryCriteria criteria =
                AdminOrderAssignmentQueryCriteria.of(
                        orderId,
                        page,
                        size
                );

        Page<DeliveryAssignment> assignments =
                assignmentRepository.findByOrderId(
                        criteria.orderId(),
                        criteria.pageRequest()
                );

        List<DeliveryAssignment> content = assignments.getContent();

        Set<Long> shipperIds = content.stream()
                .map(DeliveryAssignment::getShipperId)
                .collect(Collectors.toUnmodifiableSet());

        Map<Long, ShipperPublicSummary> shippersById =
                shipperPublicQueryService.getPublicSummaries(
                        shipperIds
                );

        List<AdminOrderAssignmentResponse> responses =
                content.stream()
                        .map(assignment ->
                                assignmentMapper
                                        .toAdminOrderAssignmentResponse(
                                                assignment,
                                                requireShipper(
                                                        shippersById,
                                                        assignment
                                                                .getShipperId()
                                                )
                                        )
                        )
                        .toList();

        return PagedData
                .<AdminOrderAssignmentResponse>builder()
                .page(assignments.getNumber())
                .size(assignments.getSize())
                .totalElements(assignments.getTotalElements())
                .totalPages(assignments.getTotalPages())
                .content(responses)
                .build();
    }

    private ShipperPublicSummary requireShipper(
            Map<Long, ShipperPublicSummary> shippersById,
            Long shipperId
    ) {
        ShipperPublicSummary shipper = shippersById.get(shipperId);

        if (shipper == null) {
            throw new IllegalStateException(
                    "Assignment Shipper public summary is missing"
            );
        }

        return shipper;
    }
}