package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.api.dto.response.ShipperArrivalResponse;
import com.project.delivery.assignment.internal.entity.DeliveryAssignment;
import com.project.delivery.assignment.internal.mapper.DeliveryAssignmentMapper;
import com.project.delivery.assignment.internal.model.LockedAssignmentDelivery;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.order.api.dto.response.AssignmentOrderStateSnapshot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ShipperArrivalTransactionalServiceTest {

    private static final Long ASSIGNMENT_ID = 1L;
    private static final Long ORDER_ID = 2L;
    private static final Long SHIPPER_ID = 3L;
    private static final Instant ASSIGNED_AT = Instant.now().minusSeconds(600);

    private final AssignmentDeliveryStateService stateService = mock();
    private final AssignmentOrderStateSnapshot order = mock();
    private final ShipperArrivalTransactionalService service = new ShipperArrivalTransactionalService(
            stateService, Mappers.getMapper(DeliveryAssignmentMapper.class));

    private DeliveryAssignment assignment;

    @BeforeEach
    void setUp() {
        assignment = DeliveryAssignment.createManually(ORDER_ID, SHIPPER_ID, ASSIGNED_AT);
        assignment.setId(ASSIGNMENT_ID);
        when(stateService.lock(ORDER_ID, ASSIGNMENT_ID, SHIPPER_ID))
                .thenReturn(new LockedAssignmentDelivery(order, assignment));
    }

    @Test
    void arriveAtPickup_recordsTimeAndKeepsItOnReplay() {
        when(order.status()).thenReturn(OrderStatus.ASSIGNED);

        ShipperArrivalResponse first = arriveAtPickup();
        givenInDelivery();

        assertEquals(ASSIGNMENT_ID, first.assignmentId());
        assertNotNull(first.pickupArrivedAt());
        assertNull(first.deliveryArrivedAt());
        assertEquals(first, arriveAtPickup());
    }

    @Test
    void arriveAtPickup_afterPickup_isRejected() {
        givenInDelivery();

        assertNotAllowed(this::arriveAtPickup);
        assertNull(assignment.getPickupArrivedAt());
    }

    @Test
    void arriveAtDelivery_withoutPickupArrival_isAllowed() {
        givenInDelivery();

        ShipperArrivalResponse first = arriveAtDelivery();

        assertNull(first.pickupArrivedAt());
        assertNotNull(first.deliveryArrivedAt());
        assertEquals(first, arriveAtDelivery());
    }

    @Test
    void arriveAtDelivery_beforeDeliveryStarts_isRejected() {
        when(order.status()).thenReturn(OrderStatus.ASSIGNED);

        assertNotAllowed(this::arriveAtDelivery);
        assertNull(assignment.getDeliveryArrivedAt());
    }

    private ShipperArrivalResponse arriveAtPickup() {
        return service.arriveAtPickup(ASSIGNMENT_ID, ORDER_ID, SHIPPER_ID);
    }

    private ShipperArrivalResponse arriveAtDelivery() {
        return service.arriveAtDelivery(ASSIGNMENT_ID, ORDER_ID, SHIPPER_ID);
    }

    private void givenInDelivery() {
        Instant deliveryStartedAt = Instant.now().minusSeconds(60);
        assignment.markPickedUp(deliveryStartedAt);
        assignment.markDeliveryStarted(deliveryStartedAt);
        when(order.status()).thenReturn(OrderStatus.IN_DELIVERY);
    }

    private static void assertNotAllowed(Runnable action) {
        BusinessException error = assertThrows(BusinessException.class, action::run);
        assertEquals(ErrorCode.DELIVERY_ACTION_NOT_ALLOWED, error.getCode());
    }
}
