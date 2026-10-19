package com.project.order_and_delivery_management.assignment.internal.service;

import com.project.order_and_delivery_management.assignment.api.event.DeliveryAssignmentUpdatedEvent;
import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryAssignment;
import com.project.order_and_delivery_management.assignment.internal.mapper.DeliveryAssignmentMapper;
import com.project.order_and_delivery_management.assignment.internal.model.*;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.order_and_delivery_management.cod.api.dto.request.RecordCodAdvanceCommand;
import com.project.order_and_delivery_management.cod.api.dto.request.RecordCodCollectionCommand;
import com.project.order_and_delivery_management.cod.api.dto.response.CodAdvanceSnapshot;
import com.project.order_and_delivery_management.cod.api.dto.response.CodCollectionSnapshot;
import com.project.order_and_delivery_management.cod.api.service.CodAdvanceService;
import com.project.order_and_delivery_management.cod.api.service.CodCollectionService;
import com.project.order_and_delivery_management.core.constant.*;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.order_and_delivery_management.order.api.service.OrderAssignmentService;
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
public class ShipperPickupTransactionalService {

    private final OrderAssignmentService orderService;
    private final DeliveryAssignmentRepository assignmentRepository;
    private final CodAdvanceService codAdvanceService;
    private final DeliveryProofService proofService;
    private final CodCollectionService codCollectionService;
    private final AssignmentDeliveryStateService stateService;
    private final DeliveryAssignmentMapper assignmentMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public ShipperPickupResult confirm(
            Long assignmentId,
            Long orderId,
            Long shipperId,
            List<StagedDeliveryProofImage> stagedImages
    ) {

        LockedAssignmentDelivery state =
                stateService.lock(orderId, assignmentId, shipperId);

        AssignmentOrderStateSnapshot order = state.order();
        DeliveryAssignment assignment = state.assignment();

        boolean pickupAlreadyCompleted = switch (order.status()) {
            case PICKED_UP, IN_DELIVERY, DELIVERED, RETURNING, RETURNED -> true;
            default -> false;
        };

        if (pickupAlreadyCompleted) {
            return replay(order, assignment);
        }

        if (assignment.getStatus() != DeliveryAssignmentStatus.ACTIVE
                || order.status() != OrderStatus.ASSIGNED) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.DELIVERY_PICKUP_NOT_ALLOWED
            );
        }

        if (assignment.getPickedUpAt() != null) {
            throw new IllegalStateException(
                    "ASSIGNED Order has an already picked-up Assignment"
            );
        }

        Instant pickedUpAt = Instant.now().truncatedTo(ChronoUnit.MICROS);

        CodAdvanceSnapshot advance =
                codAdvanceService.recordForPickup(
                        new RecordCodAdvanceCommand(
                                orderId,
                                assignmentId,
                                shipperId,
                                pickedUpAt
                        )
                );

        CodCollectionSnapshot senderCollection =
                codCollectionService.recordSenderCollectionForPickup(
                        new RecordCodCollectionCommand(
                                orderId,
                                assignmentId,
                                shipperId,
                                pickedUpAt
                        )
                );

        List<DeliveryProofSnapshot> proofs =
                proofService.attach(
                        new AttachDeliveryProofCommand(
                                orderId,
                                assignmentId,
                                shipperId,
                                DeliveryProofType.PICKUP,
                                pickedUpAt,
                                stagedImages
                        )
                );

        if (!assignment.markPickedUp(pickedUpAt)) {
            throw new IllegalStateException(
                    "Active Assignment was not marked as picked up"
            );
        }

        orderService.markPickedUp(orderId, pickedUpAt);
        assignmentRepository.flush();

        eventPublisher.publishEvent(
                new DeliveryAssignmentUpdatedEvent(
                        assignmentId,
                        orderId,
                        shipperId,
                        DeliveryAssignmentUpdateType.PICKED_UP,
                        pickedUpAt
                )
        );

        return new ShipperPickupResult(
                assignmentMapper.toPickupResponse(
                        assignmentId,
                        orderId,
                        pickedUpAt,
                        advance,
                        senderCollection,
                        proofs
                ),
                true
        );
    }

    private ShipperPickupResult replay(
            AssignmentOrderStateSnapshot order,
            DeliveryAssignment assignment
    ) {
        Instant pickedUpAt = assignment.getPickedUpAt();

        if (pickedUpAt == null) {
            throw new IllegalStateException(
                    "PICKED_UP Order has Assignment without pickup time"
            );
        }

        CodAdvanceSnapshot advance =
                codAdvanceService.requireRecordedForPickup(
                        new RecordCodAdvanceCommand(
                                order.orderId(),
                                assignment.getId(),
                                assignment.getShipperId(),
                                pickedUpAt
                        )
                );

        CodCollectionSnapshot senderCollection =
                codCollectionService.requireRecordedSenderCollection(
                        new RecordCodCollectionCommand(
                                order.orderId(),
                                assignment.getId(),
                                assignment.getShipperId(),
                                pickedUpAt
                        )
                );

        List<DeliveryProofSnapshot> proofs = proofService.requireRecorded(
                order.orderId(),
                assignment.getId(),
                assignment.getShipperId(),
                DeliveryProofType.PICKUP,
                pickedUpAt
        );

        return new ShipperPickupResult(
                assignmentMapper.toPickupResponse(
                        assignment.getId(),
                        order.orderId(),
                        pickedUpAt,
                        advance,
                        senderCollection,
                        proofs
                ),
                false
        );
    }


}