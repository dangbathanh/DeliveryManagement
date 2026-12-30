package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.api.event.DeliveryAssignmentUpdatedEvent;
import com.project.delivery.assignment.internal.entity.DeliveryAssignment;
import com.project.delivery.assignment.internal.mapper.DeliveryAssignmentMapper;
import com.project.delivery.assignment.internal.model.LockedAssignmentDelivery;
import com.project.delivery.assignment.internal.model.ShipperPickupResult;
import com.project.delivery.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.delivery.order.api.service.OrderAssignmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ShipperPickupTransactionalServiceTest {

    private static final Long ASSIGNMENT_ID = 1L;
    private static final Long ORDER_ID = 2L;
    private static final Long SHIPPER_ID = 3L;
    private static final Instant ASSIGNED_AT = Instant.now().minusSeconds(600);

    private final OrderAssignmentService orderService = mock();
    private final DeliveryAssignmentRepository assignmentRepository = mock();
    private final DeliveryProofService proofService = mock();
    private final AssignmentCashEntryService cashEntryService = mock();
    private final AssignmentDeliveryStateService stateService = mock();
    private final DeliveryAssignmentMapper assignmentMapper = mock();
    private final ApplicationEventPublisher eventPublisher = mock();
    private final AssignmentOrderStateSnapshot order = mock();
    private final ShipperPickupTransactionalService service =
            new ShipperPickupTransactionalService(
                    orderService,
                    assignmentRepository,
                    proofService,
                    cashEntryService,
                    stateService,
                    assignmentMapper,
                    eventPublisher
            );

    private DeliveryAssignment assignment;

    @BeforeEach
    void setUp() {
        assignment = DeliveryAssignment.createManually(ORDER_ID, SHIPPER_ID, ASSIGNED_AT);
        assignment.setId(ASSIGNMENT_ID);
        when(order.status()).thenReturn(OrderStatus.ASSIGNED);
        when(stateService.lock(ORDER_ID, ASSIGNMENT_ID, SHIPPER_ID))
                .thenReturn(new LockedAssignmentDelivery(order, assignment));
    }

    @Test
    void confirm_withoutPickupArrival_isRejected() {
        BusinessException error = assertThrows(BusinessException.class, this::confirm);

        assertEquals(HttpStatus.CONFLICT, error.getHttpStatus());
        assertEquals(ErrorCode.DELIVERY_PICKUP_NOT_ALLOWED, error.getCode());
        assertNull(assignment.getPickedUpAt());
        verifyNoInteractions(orderService, cashEntryService, proofService, eventPublisher);
    }

    @Test
    void confirm_afterPickupArrival_isRecorded() {
        assignment.markPickupArrived(Instant.now().minusSeconds(30));

        ShipperPickupResult result = confirm();

        assertTrue(result.newlyPickedUp());
        assertNotNull(assignment.getPickedUpAt());
        verify(orderService).markPickedUp(ORDER_ID, assignment.getPickedUpAt());
        verify(eventPublisher).publishEvent(any(DeliveryAssignmentUpdatedEvent.class));
    }

    private ShipperPickupResult confirm() {
        return service.confirm(ASSIGNMENT_ID, ORDER_ID, SHIPPER_ID, List.of());
    }
}
