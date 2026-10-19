package com.project.order_and_delivery_management.assignment.internal.service;

import com.project.order_and_delivery_management.assignment.api.dto.response.ShipperDeliveryCompletionResponse;
import com.project.order_and_delivery_management.assignment.api.event.DeliveryAssignmentUpdatedEvent;
import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryAssignment;
import com.project.order_and_delivery_management.assignment.internal.mapper.DeliveryAssignmentMapper;
import com.project.order_and_delivery_management.assignment.internal.model.*;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.order_and_delivery_management.cod.api.service.CodReceivableService;
import com.project.order_and_delivery_management.core.constant.*;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.order_and_delivery_management.order.api.service.OrderAssignmentService;
import com.project.order_and_delivery_management.settlement.api.service.AssignmentSettlementService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;


@Service
@RequiredArgsConstructor
public class ShipperDeliveryCompletionTransactionalService {

    private final OrderAssignmentService orderService;
    private final DeliveryAssignmentRepository assignmentRepository;
    private final CodReceivableService codReceivableService;
    private final DeliveryProofService proofService;
    private final AssignmentDeliveryStateService stateService;
    private final DeliveryAssignmentMapper assignmentMapper;
    private final AssignmentSettlementService settlementService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public ShipperDeliveryCompletionResult complete(
            Long assignmentId,
            Long orderId,
            Long shipperId,
            List<StagedDeliveryProofImage> stagedImages
    ) {
        LockedAssignmentDelivery state =
                stateService.lock(orderId, assignmentId, shipperId);

        AssignmentOrderStateSnapshot order = state.order();
        DeliveryAssignment assignment = state.assignment();
        if (order.status() == OrderStatus.DELIVERED) {
            return replay(order, assignment);
        }

        if (assignment.getStatus() != DeliveryAssignmentStatus.ACTIVE
                || order.status() != OrderStatus.IN_DELIVERY) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.DELIVERY_COMPLETION_NOT_ALLOWED
            );
        }

        if (assignment.getDeliveryStartedAt() == null) {
            throw new IllegalStateException(
                    "IN_DELIVERY Order has Assignment without delivery start time"
            );
        }

        CodReceivableStatus receivableStatus =
                codReceivableService
                        .requireReadyForDeliveryCompletion(orderId);

        Instant deliveredAt = Instant.now()
                .truncatedTo(ChronoUnit.MICROS);

        List<DeliveryProofSnapshot> proofs = proofService.attach(
                new AttachDeliveryProofCommand(
                        orderId,
                        assignmentId,
                        shipperId,
                        DeliveryProofType.DELIVERY,
                        deliveredAt,
                        stagedImages
                )
        );

        if (!assignment.complete(deliveredAt)) {
            throw new IllegalStateException(
                    "Active Assignment was not completed"
            );
        }

        AssignmentOrderStateSnapshot deliveredOrder =
                orderService.markDelivered(
                        orderId,
                        deliveredAt
                );

        assignmentRepository.flush();

        settlementService.settle(
                assignmentMapper.toSettlementCommand(
                        assignment,
                        deliveredOrder,
                        OrderOutcomeType.DELIVERY,
                        deliveredAt
                )
        );

        eventPublisher.publishEvent(
                new DeliveryAssignmentUpdatedEvent(
                        assignmentId,
                        orderId,
                        shipperId,
                        DeliveryAssignmentUpdateType.DELIVERY_COMPLETED,
                        deliveredAt
                )
        );

        ShipperDeliveryCompletionResponse response =
                assignmentMapper.toDeliveryCompletionResponse(
                        assignment,
                        orderId,
                        deliveredAt,
                        proofs,
                        receivableStatus
                );

        return new ShipperDeliveryCompletionResult(response, true);
    }

    private ShipperDeliveryCompletionResult replay(
            AssignmentOrderStateSnapshot order,
            DeliveryAssignment assignment
    ) {
        if (assignment.getStatus()
                != DeliveryAssignmentStatus.COMPLETED
                || assignment.getEndedAt() == null
                || assignment.getDeliveryStartedAt() == null) {
            throw new IllegalStateException(
                    "DELIVERED Order has incomplete Assignment state"
            );
        }

        CodReceivableStatus receivableStatus =
                codReceivableService
                        .requireReadyForDeliveryCompletion(
                                order.orderId()
                        );

        List<DeliveryProofSnapshot> proofs =
                proofService.findByAssignment(
                        assignment.getId(),
                        DeliveryProofType.DELIVERY
                );

        if (proofs.isEmpty()) {
            throw new IllegalStateException(
                    "Completed Assignment has no delivery proof"
            );
        }

        ShipperDeliveryCompletionResponse response =
                assignmentMapper.toDeliveryCompletionResponse(
                        assignment,
                        order.orderId(),
                        assignment.getEndedAt(),
                        proofs,
                        receivableStatus
                );

        return new ShipperDeliveryCompletionResult(response, false);
    }


}