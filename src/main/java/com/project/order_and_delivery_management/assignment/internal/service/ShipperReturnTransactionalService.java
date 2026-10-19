package com.project.order_and_delivery_management.assignment.internal.service;

import com.project.order_and_delivery_management.assignment.api.dto.request.FailDeliveryRequest;
import com.project.order_and_delivery_management.assignment.api.event.DeliveryAssignmentUpdatedEvent;
import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryAssignment;
import com.project.order_and_delivery_management.assignment.internal.mapper.DeliveryAssignmentMapper;
import com.project.order_and_delivery_management.assignment.internal.model.*;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.order_and_delivery_management.cod.api.dto.request.CompleteCodReturnCommand;
import com.project.order_and_delivery_management.cod.api.dto.request.StartCodReturnCommand;
import com.project.order_and_delivery_management.cod.api.dto.response.CodReturnSnapshot;
import com.project.order_and_delivery_management.cod.api.service.CodReturnService;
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
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ShipperReturnTransactionalService {

    private final AssignmentDeliveryStateService stateService;
    private final OrderAssignmentService orderService;
    private final DeliveryAssignmentRepository assignmentRepository;
    private final CodReturnService codReturnService;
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

            CodReturnSnapshot cashFlow =
                    codReturnService.requireReturnState(
                            orderId, assignmentId, shipperId);

            return result(order, assignment, cashFlow, false);
        }

        Instant startedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);

        CodReturnSnapshot cashFlow = codReturnService.startReturn(
                new StartCodReturnCommand(
                        orderId,
                        assignmentId,
                        shipperId,
                        order.returnFeeAmount(),
                        order.returnFeePayer(),
                        order.currency(),
                        startedAt));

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

        return result(returningOrder, assignment, cashFlow, true);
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

        CodReturnSnapshot existing =
                codReturnService.requireReturnState(orderId, assignmentId, shipperId);

        requireCashFlow(order, assignment, existing);

        if (order.status() == OrderStatus.RETURNED) {
            return result(order, assignment, existing, false);
        }

        Instant completedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);

        CodReturnSnapshot collected = codReturnService.completeReturn(
                new CompleteCodReturnCommand(
                        orderId, assignmentId, shipperId, completedAt));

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

        return result(returnedOrder, assignment, collected, true);
    }

    private ShipperReturnResult result(
            AssignmentOrderStateSnapshot order,
            DeliveryAssignment assignment,
            CodReturnSnapshot cashFlow,
            boolean newlyRecorded
    ) {
        stateService.requireCompatible(order, assignment);
        requireCashFlow(order, assignment, cashFlow);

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
                        assignment, order, cashFlow, failureProofs, returnProofs),
                newlyRecorded);
    }

    private void requireCashFlow(
            AssignmentOrderStateSnapshot order,
            DeliveryAssignment assignment,
            CodReturnSnapshot cashFlow
    ) {
        boolean identityMatches = Objects.equals(cashFlow.orderId(), order.orderId())
                && Objects.equals(cashFlow.assignmentId(), assignment.getId())
                && Objects.equals(cashFlow.shipperId(), assignment.getShipperId())
                && Objects.equals(cashFlow.senderCustomerId(), order.customerId());

        if (!identityMatches) {
            throw new IllegalStateException("Order and return cash flow identities differ");
        }

        boolean pricingMatches = Objects.equals(
                order.returnFeeAmount(), cashFlow.returnFeeAmount())
                && Objects.equals(order.currency(), cashFlow.currency())
                && order.returnFeePayer() == ShippingFeePayer.SENDER;

        if (!pricingMatches) {
            throw new IllegalStateException("Order and return cash flow pricing differ");
        }

        CodReceivableStatus expectedStatus =
                order.status() == OrderStatus.RETURNED
                        ? CodReceivableStatus.RETURNED
                        : CodReceivableStatus.RETURNING;

        if (cashFlow.receivableStatus() != expectedStatus) {
            throw new IllegalStateException("Order and COD return statuses differ");
        }

        if (!Objects.equals(order.returnStartedAt(), cashFlow.startedAt())
                || !Objects.equals(order.returnedAt(), cashFlow.completedAt())) {
            throw new IllegalStateException("Order and COD return times differ");
        }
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