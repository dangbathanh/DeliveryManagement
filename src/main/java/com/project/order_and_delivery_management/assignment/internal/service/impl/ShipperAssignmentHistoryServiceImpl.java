package com.project.order_and_delivery_management.assignment.internal.service.impl;

import com.project.order_and_delivery_management.assignment.api.dto.response.DeliveryProofMetadataResponse;
import com.project.order_and_delivery_management.assignment.api.dto.response.ShipperAssignmentHistoryDetailResponse;
import com.project.order_and_delivery_management.assignment.api.dto.response.ShipperAssignmentHistorySummaryResponse;
import com.project.order_and_delivery_management.assignment.api.service.ShipperAssignmentHistoryService;
import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryAssignment;
import com.project.order_and_delivery_management.assignment.internal.mapper.DeliveryProofMapper;
import com.project.order_and_delivery_management.assignment.internal.model.ShipperAssignmentHistoryCriteria;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryProofRepository;
import com.project.order_and_delivery_management.assignment.internal.repository.ShipperAssignmentHistorySpecifications;
import com.project.order_and_delivery_management.cod.api.dto.request.CodAssignmentCashFlowQuery;
import com.project.order_and_delivery_management.cod.api.dto.response.CodAssignmentCashFlowSnapshot;
import com.project.order_and_delivery_management.cod.api.service.CodAssignmentCashFlowQueryService;
import com.project.order_and_delivery_management.core.constant.CodReceivableStatus;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentStatus;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.OrderStatus;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.order.api.dto.response.AssignedOrderSnapshot;
import com.project.order_and_delivery_management.order.api.dto.response.OfferOrderPreview;
import com.project.order_and_delivery_management.order.api.service.OrderAssignmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ShipperAssignmentHistoryServiceImpl
        implements ShipperAssignmentHistoryService {

    private static final Set<DeliveryAssignmentStatus> TERMINAL_STATUSES =
            Set.of(
                    DeliveryAssignmentStatus.COMPLETED,
                    DeliveryAssignmentStatus.CANCELLED
            );

    private final DeliveryAssignmentRepository assignmentRepository;
    private final DeliveryProofRepository proofRepository;
    private final DeliveryProofMapper proofMapper;
    private final OrderAssignmentService orderService;
    private final CodAssignmentCashFlowQueryService cashFlowService;

    @Override
    @Transactional(
            readOnly = true,
            isolation = Isolation.REPEATABLE_READ
    )
    public PagedData<ShipperAssignmentHistorySummaryResponse> getHistory(
            Long shipperId,
            DeliveryAssignmentStatus status,
            Instant endedFrom,
            Instant endedTo,
            int page,
            int size
    ) {
        ShipperAssignmentHistoryCriteria criteria =
                ShipperAssignmentHistoryCriteria.of(
                        shipperId,
                        status,
                        endedFrom,
                        endedTo,
                        page,
                        size
                );

        Page<DeliveryAssignment> assignments =
                assignmentRepository.findAll(
                        ShipperAssignmentHistorySpecifications.from(
                                criteria
                        ),
                        criteria.pageRequest()
                );

        List<DeliveryAssignment> content =
                assignments.getContent();

        Set<Long> orderIds = content.stream()
                .map(DeliveryAssignment::getOrderId)
                .collect(Collectors.toSet());

        Map<Long, OfferOrderPreview> previews =
                orderService.getOfferPreviews(orderIds);

        Map<Long, CodAssignmentCashFlowSnapshot> cashFlows =
                getCompletedCashFlows(content);

        List<ShipperAssignmentHistorySummaryResponse> responses =
                content.stream()
                        .map(assignment -> toSummary(
                                assignment,
                                requirePreview(
                                        previews,
                                        assignment.getOrderId()
                                ),
                                cashFlows.get(assignment.getId())
                        ))
                        .toList();

        return PagedData
                .<ShipperAssignmentHistorySummaryResponse>builder()
                .page(assignments.getNumber())
                .size(assignments.getSize())
                .totalElements(assignments.getTotalElements())
                .totalPages(assignments.getTotalPages())
                .content(responses)
                .build();
    }

    @Override
    @Transactional(
            readOnly = true,
            isolation = Isolation.REPEATABLE_READ
    )
    public ShipperAssignmentHistoryDetailResponse getHistoryDetail(
            Long shipperId,
            Long assignmentId
    ) {
        validateIdentity(shipperId, assignmentId);

        DeliveryAssignment assignment = assignmentRepository
                .findByIdAndShipperIdAndStatusIn(
                        assignmentId,
                        shipperId,
                        TERMINAL_STATUSES
                )
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.DELIVERY_ASSIGNMENT_NOT_FOUND
                ));

        requireTerminalAssignment(assignment);

        OfferOrderPreview preview = requirePreview(
                orderService.getOfferPreviews(
                        Set.of(assignment.getOrderId())
                ),
                assignment.getOrderId()
        );

        if (assignment.getStatus()
                == DeliveryAssignmentStatus.CANCELLED) {
            return cancelledDetail(assignment, preview);
        }

        AssignedOrderSnapshot completedOrder =
                orderService.getCompletedAssignmentOrder(
                        assignment.getOrderId()
                );

        CodAssignmentCashFlowSnapshot cashFlow =
                requireCashFlow(
                        getCompletedCashFlows(List.of(assignment)),
                        assignment.getId()
                );

        List<DeliveryProofMetadataResponse> proofs =
                proofRepository
                        .findByAssignmentIdOrderByRecordedAtAscSequenceAsc(
                                assignment.getId()
                        )
                        .stream()
                        .map(proofMapper::toMetadataResponse)
                        .toList();

        validateCompletedState(
                assignment,
                completedOrder,
                cashFlow
        );

        return new ShipperAssignmentHistoryDetailResponse(
                assignment.getId(),
                assignment.getOfferId(),
                assignment.getStatus(),
                assignment.getAssignedAt(),
                assignment.getPickedUpAt(),
                assignment.getDeliveryStartedAt(),
                assignment.getReturnStartedAt(),
                assignment.getEndedAt(),
                assignment.getCancelledBy(),
                assignment.getCancellationReason(),
                preview,
                completedOrder,
                cashFlow,
                proofs
        );
    }

    private Map<Long, CodAssignmentCashFlowSnapshot>
    getCompletedCashFlows(
            Collection<DeliveryAssignment> assignments
    ) {
        List<CodAssignmentCashFlowQuery> queries =
                assignments.stream()
                        .filter(assignment ->
                                assignment.getStatus()
                                        == DeliveryAssignmentStatus.COMPLETED
                        )
                        .map(assignment ->
                                new CodAssignmentCashFlowQuery(
                                        assignment.getOrderId(),
                                        assignment.getId(),
                                        assignment.getShipperId()
                                )
                        )
                        .toList();

        return cashFlowService.getForAssignments(queries);
    }

    private ShipperAssignmentHistorySummaryResponse toSummary(
            DeliveryAssignment assignment,
            OfferOrderPreview preview,
            CodAssignmentCashFlowSnapshot cashFlow
    ) {
        requireTerminalAssignment(assignment);

        if (assignment.getStatus()
                == DeliveryAssignmentStatus.COMPLETED
                && cashFlow == null) {
            throw new IllegalStateException(
                    "Completed Assignment cash flow is missing"
            );
        }

        if (assignment.getStatus()
                == DeliveryAssignmentStatus.CANCELLED
                && cashFlow != null) {
            throw new IllegalStateException(
                    "Cancelled Assignment contains cash flow"
            );
        }

        return new ShipperAssignmentHistorySummaryResponse(
                assignment.getId(),
                assignment.getOfferId(),
                assignment.getStatus(),
                assignment.getAssignedAt(),
                assignment.getEndedAt(),
                assignment.getCancelledBy(),
                preview,
                cashFlow == null ? null : cashFlow.totals()
        );
    }

    private ShipperAssignmentHistoryDetailResponse cancelledDetail(
            DeliveryAssignment assignment,
            OfferOrderPreview preview
    ) {
        boolean valid = assignment.getEndedAt() != null
                && assignment.getPickedUpAt() == null
                && assignment.getDeliveryStartedAt() == null
                && assignment.getReturnStartedAt() == null
                && assignment.getCancelledBy() != null;

        if (!valid) {
            throw new IllegalStateException(
                    "Cancelled Assignment lifecycle is inconsistent"
            );
        }

        return new ShipperAssignmentHistoryDetailResponse(
                assignment.getId(),
                assignment.getOfferId(),
                assignment.getStatus(),
                assignment.getAssignedAt(),
                null,
                null,
                null,
                assignment.getEndedAt(),
                assignment.getCancelledBy(),
                assignment.getCancellationReason(),
                preview,
                null,
                null,
                List.of()
        );
    }

    private void validateCompletedState(
            DeliveryAssignment assignment,
            AssignedOrderSnapshot order,
            CodAssignmentCashFlowSnapshot cashFlow
    ) {
        boolean identityMatches = Objects.equals(
                assignment.getOrderId(),
                order.orderId()
        )
                && Objects.equals(
                assignment.getOrderId(),
                cashFlow.orderId()
        )
                && Objects.equals(
                assignment.getId(),
                cashFlow.assignmentId()
        )
                && Objects.equals(
                assignment.getShipperId(),
                cashFlow.shipperId()
        );

        if (!identityMatches
                || assignment.getPickedUpAt() == null
                || assignment.getDeliveryStartedAt() == null
                || assignment.getEndedAt() == null) {
            throw new IllegalStateException(
                    "Completed Assignment history is inconsistent"
            );
        }

        if (assignment.getReturnStartedAt() == null) {
            if (order.status() != OrderStatus.DELIVERED
                    || cashFlow.receivableStatus()
                    != CodReceivableStatus.NOT_REQUIRED
                    && cashFlow.receivableStatus()
                    != CodReceivableStatus.COLLECTED) {
                throw new IllegalStateException(
                        "Delivered Assignment terminal states differ"
                );
            }

            return;
        }

        boolean returned = order.status() == OrderStatus.RETURNED
                && cashFlow.receivableStatus()
                == CodReceivableStatus.RETURNED
                && Objects.equals(
                assignment.getReturnStartedAt(),
                order.returnStartedAt()
        )
                && Objects.equals(
                assignment.getEndedAt(),
                order.returnedAt()
        );

        if (!returned) {
            throw new IllegalStateException(
                    "Returned Assignment terminal states differ"
            );
        }
    }

    private void requireTerminalAssignment(
            DeliveryAssignment assignment
    ) {
        if (!TERMINAL_STATUSES.contains(assignment.getStatus())
                || assignment.getEndedAt() == null) {
            throw new IllegalStateException(
                    "Assignment history contains a non-terminal entry"
            );
        }
    }

    private OfferOrderPreview requirePreview(
            Map<Long, OfferOrderPreview> previews,
            Long orderId
    ) {
        OfferOrderPreview preview = previews.get(orderId);

        if (preview == null) {
            throw new IllegalStateException(
                    "Assignment history Order preview is missing"
            );
        }

        return preview;
    }

    private CodAssignmentCashFlowSnapshot requireCashFlow(
            Map<Long, CodAssignmentCashFlowSnapshot> cashFlows,
            Long assignmentId
    ) {
        CodAssignmentCashFlowSnapshot cashFlow =
                cashFlows.get(assignmentId);

        if (cashFlow == null) {
            throw new IllegalStateException(
                    "Completed Assignment cash flow is missing"
            );
        }

        return cashFlow;
    }

    private void validateIdentity(
            Long shipperId,
            Long assignmentId
    ) {
        if (shipperId == null || shipperId <= 0) {
            throw new IllegalArgumentException(
                    "Shipper ID must be greater than zero"
            );
        }

        if (assignmentId == null || assignmentId <= 0) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }
}