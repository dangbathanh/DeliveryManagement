package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.api.dto.response.ShipperArrivalResponse;
import com.project.delivery.assignment.internal.entity.DeliveryAssignment;
import com.project.delivery.assignment.internal.mapper.DeliveryAssignmentMapper;
import com.project.delivery.assignment.internal.model.LockedAssignmentDelivery;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.core.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class ShipperArrivalTransactionalService {

    private final AssignmentDeliveryStateService stateService;
    private final DeliveryAssignmentMapper assignmentMapper;

    @Transactional
    public ShipperArrivalResponse arriveAtPickup(Long assignmentId, Long orderId, Long shipperId) {
        LockedAssignmentDelivery state = stateService.lock(orderId, assignmentId, shipperId);
        DeliveryAssignment assignment = state.assignment();

        if (assignment.getPickupArrivedAt() == null) {
            requireOrderStatus(state, OrderStatus.ASSIGNED);
            assignment.markPickupArrived(currentTime());
        }

        return assignmentMapper.toArrivalResponse(assignment);
    }

    @Transactional
    public ShipperArrivalResponse arriveAtDelivery(Long assignmentId, Long orderId, Long shipperId) {
        LockedAssignmentDelivery state = stateService.lock(orderId, assignmentId, shipperId);
        DeliveryAssignment assignment = state.assignment();

        if (assignment.getDeliveryArrivedAt() == null) {
            requireOrderStatus(state, OrderStatus.IN_DELIVERY);
            assignment.markDeliveryArrived(currentTime());
        }

        return assignmentMapper.toArrivalResponse(assignment);
    }

    private void requireOrderStatus(LockedAssignmentDelivery state, OrderStatus expected) {
        if (state.order().status() != expected) {
            throw new BusinessException(HttpStatus.CONFLICT, ErrorCode.DELIVERY_ACTION_NOT_ALLOWED);
        }
    }

    private Instant currentTime() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }
}
