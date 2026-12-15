package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.api.dto.request.FailDeliveryRequest;
import com.project.delivery.assignment.api.event.DeliveryAssignmentUpdatedEvent;
import com.project.delivery.assignment.internal.entity.DeliveryAssignment;
import com.project.delivery.assignment.internal.mapper.DeliveryAssignmentMapper;
import com.project.delivery.assignment.internal.model.*;
import com.project.delivery.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.delivery.assignment.api.dto.response.AssignmentCashFlowResponse;
import com.project.delivery.assignment.api.dto.response.ReturnCashObligationResponse;
import com.project.delivery.core.constant.*;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.delivery.order.api.service.OrderAssignmentService;
import com.project.delivery.settlement.api.service.AssignmentSettlementService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ShipperReturnTransactionalService {

    private final AssignmentDeliveryStateService stateService;
    private final OrderAssignmentService orderService;
    private final DeliveryAssignmentRepository assignmentRepository;
    private final AssignmentCashEntryService cashEntryService;
    private final DeliveryProofService proofService;
    private final DeliveryAssignmentMapper assignmentMapper;
    private final AssignmentSettlementService settlementService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public ShipperReturnResult failDelivery(
            Long orderId,
            Long assignmentId,
            Long shipperId,
            FailDeliveryRequest request,
            List<StagedDeliveryProofImage> images
    ) {
        requireRequest(request);

        LockedAssignmentDelivery state =
                stateService.lock(orderId, assignmentId, shipperId);

        AssignmentOrderStateSnapshot order = state.order();
        DeliveryAssignment assignment = state.assignment();

        stateService.requireProofAllowed(order, DeliveryProofType.DELIVERY_FAILED);

        boolean replay = order.status() == OrderStatus.RETURNING
                || order.status() == OrderStatus.RETURNED;

        if (replay) {
            requireSameFailure(order, request);
            return result(order, assignment, false);
        }

        Instant startedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);

        if (!assignment.markReturnStarted(startedAt)) {
            throw new IllegalStateException("Assignment return was already started");
        }

        AssignmentOrderStateSnapshot returningOrder = orderService.startReturn(
                orderId, request.reason(), request.note(), startedAt);

        proofService.attach(new AttachDeliveryProofCommand(
                orderId,
                assignmentId,
                shipperId,
                DeliveryProofType.DELIVERY_FAILED,
                startedAt,
                images));

        assignmentRepository.flush();

        eventPublisher.publishEvent(
                new DeliveryAssignmentUpdatedEvent(
                        assignmentId,
                        orderId,
                        shipperId,
                        DeliveryAssignmentUpdateType.RETURN_STARTED,
                        startedAt
                )
        );

        return result(returningOrder, assignment, true);
    }

    @Transactional
    public ShipperReturnResult completeReturn(
            Long orderId,
            Long assignmentId,
            Long shipperId,
            List<StagedDeliveryProofImage> images
    ) {
        LockedAssignmentDelivery state =
                stateService.lock(orderId, assignmentId, shipperId);

        AssignmentOrderStateSnapshot order = state.order();
        DeliveryAssignment assignment = state.assignment();

        stateService.requireProofAllowed(order, DeliveryProofType.RETURN);

        if (order.status() == OrderStatus.RETURNED) {
            return result(order, assignment, false);
        }

        if (order.status() != OrderStatus.RETURNING) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.ORDER_RETURN_COMPLETION_NOT_ALLOWED);
        }

        Instant completedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);

        cashEntryService.recordReturn(
                assignment,
                cashEntryService.calculateReturnObligation(
                        order.expectedCashFlow(),
                        order.returnFeeAmount()),
                completedAt);

        if (!assignment.completeReturn(completedAt)) {
            throw new IllegalStateException("Assignment return was already completed");
        }

        AssignmentOrderStateSnapshot returnedOrder =
                orderService.markReturned(orderId, completedAt);

        proofService.attach(new AttachDeliveryProofCommand(
                orderId,
                assignmentId,
                shipperId,
                DeliveryProofType.RETURN,
                completedAt,
                images));

        assignmentRepository.flush();

        settlementService.settle(
                assignmentMapper.toSettlementCommand(
                        assignment,
                        returnedOrder,
                        OrderOutcomeType.RETURN,
                        completedAt
                )
        );

        eventPublisher.publishEvent(
                new DeliveryAssignmentUpdatedEvent(
                        assignmentId,
                        orderId,
                        shipperId,
                        DeliveryAssignmentUpdateType.RETURN_COMPLETED,
                        completedAt
                )
        );

        return result(returnedOrder, assignment, true);
    }

    private ShipperReturnResult result(
            AssignmentOrderStateSnapshot order,
            DeliveryAssignment assignment,
            boolean newlyRecorded
    ) {
        stateService.requireCompatible(order, assignment);
        ReturnCashObligationResponse obligation =
                cashEntryService.calculateReturnObligation(
                        order.expectedCashFlow(),
                        order.returnFeeAmount());
        AssignmentCashFlowResponse cashFlow =
                cashEntryService.getCashFlow(assignment.getId());

        List<DeliveryProofSnapshot> failureProofs = proofService.requireRecorded(
                order.orderId(),
                assignment.getId(),
                assignment.getShipperId(),
                DeliveryProofType.DELIVERY_FAILED,
                order.returnStartedAt());

        List<DeliveryProofSnapshot> returnProofs;

        if (order.status() == OrderStatus.RETURNED) {
            returnProofs = proofService.requireRecorded(
                    order.orderId(),
                    assignment.getId(),
                    assignment.getShipperId(),
                    DeliveryProofType.RETURN,
                    order.returnedAt());
        } else {
            returnProofs = proofService.findByAssignment(
                    assignment.getId(), DeliveryProofType.RETURN);

            if (!returnProofs.isEmpty()) {
                throw new IllegalStateException(
                        "RETURNING Assignment already contains return completion proof");
            }
        }

        return new ShipperReturnResult(
                assignmentMapper.toReturnResponse(
                        assignment, order, obligation, cashFlow, failureProofs, returnProofs),
                newlyRecorded);
    }

    private void requireSameFailure(
            AssignmentOrderStateSnapshot order,
            FailDeliveryRequest request
    ) {
        boolean matches = order.deliveryFailureReason() == request.reason()
                && Objects.equals(order.deliveryFailureNote(), request.note());

        if (!matches) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.DELIVERY_FAILURE_REPLAY_MISMATCH);
        }
    }

    private void requireRequest(FailDeliveryRequest request) {
        if (request == null || request.reason() == null) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, ErrorCode.VALIDATE_ERROR);
        }

        if (request.note() != null
                && request.note().length()
                > BaseConstant.DELIVERY_FAILURE_NOTE_MAX_LENGTH) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, ErrorCode.VALIDATE_ERROR);
        }
    }
}