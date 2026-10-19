package com.project.order_and_delivery_management.assignment.internal.service;

import com.project.order_and_delivery_management.assignment.api.dto.response.ShipperDeliveryStartResponse;
import com.project.order_and_delivery_management.assignment.api.event.DeliveryAssignmentUpdatedEvent;
import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryAssignment;
import com.project.order_and_delivery_management.assignment.internal.mapper.DeliveryAssignmentMapper;
import com.project.order_and_delivery_management.assignment.internal.model.LockedAssignmentDelivery;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentStatus;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentUpdateType;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.OrderStatus;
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

@Service
@RequiredArgsConstructor
public class ShipperDeliveryStartTransactionalService {

    private final OrderAssignmentService orderService;
    private final DeliveryAssignmentRepository assignmentRepository;
    private final AssignmentDeliveryStateService stateService;
    private final DeliveryAssignmentMapper assignmentMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public ShipperDeliveryStartResponse start(
            Long assignmentId,
            Long orderId,
            Long shipperId
    ) {
        LockedAssignmentDelivery state =
                stateService.lock(orderId, assignmentId, shipperId);

        AssignmentOrderStateSnapshot order = state.order();
        DeliveryAssignment assignment = state.assignment();

        boolean alreadyStarted = switch (order.status()) {
            case IN_DELIVERY, DELIVERED, RETURNING, RETURNED -> true;
            default -> false;
        };

        if (alreadyStarted) {
            return replay(order, assignment);
        }
        if (assignment.getStatus() != DeliveryAssignmentStatus.ACTIVE
                || order.status() != OrderStatus.PICKED_UP) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.DELIVERY_START_NOT_ALLOWED
            );
        }

        if (assignment.getPickedUpAt() == null) {
            throw new IllegalStateException(
                    "PICKED_UP Order has Assignment without pickup time"
            );
        }

        if (assignment.getDeliveryStartedAt() != null) {
            throw new IllegalStateException(
                    "PICKED_UP Order has Assignment with delivery start time"
            );
        }

        Instant startedAt = Instant.now()
                .truncatedTo(ChronoUnit.MICROS);

        if (!assignment.markDeliveryStarted(startedAt)) {
            throw new IllegalStateException(
                    "Active Assignment was not marked as in delivery"
            );
        }

        orderService.startDelivery(orderId, startedAt);
        assignmentRepository.flush();

        eventPublisher.publishEvent(
                new DeliveryAssignmentUpdatedEvent(
                        assignmentId,
                        orderId,
                        shipperId,
                        DeliveryAssignmentUpdateType.DELIVERY_STARTED,
                        startedAt
                )
        );

        return assignmentMapper.toDeliveryStartResponse(
                assignmentId,
                orderId,
                startedAt
        );
    }

    private ShipperDeliveryStartResponse replay(
            AssignmentOrderStateSnapshot order,
            DeliveryAssignment assignment
    ) {
        return assignmentMapper.toDeliveryStartResponse(
                assignment.getId(),
                order.orderId(),
                assignment.getDeliveryStartedAt()
        );
    }

}