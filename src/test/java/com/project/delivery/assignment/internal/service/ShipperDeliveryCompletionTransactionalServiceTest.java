package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.api.event.DeliveryAssignmentUpdatedEvent;
import com.project.delivery.assignment.internal.entity.DeliveryAssignment;
import com.project.delivery.assignment.internal.mapper.DeliveryAssignmentMapper;
import com.project.delivery.assignment.internal.model.LockedAssignmentDelivery;
import com.project.delivery.assignment.internal.model.ShipperDeliveryCompletionResult;
import com.project.delivery.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.delivery.order.api.service.OrderAssignmentService;
import com.project.delivery.settlement.api.service.AssignmentSettlementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ShipperDeliveryCompletionTransactionalServiceTest {

    private static final Long ASSIGNMENT_ID = 1L;
    private static final Long ORDER_ID = 2L;
    private static final Long SHIPPER_ID = 3L;
    private static final Instant ASSIGNED_AT = Instant.now().minusSeconds(600);
    private static final Instant DELIVERY_STARTED_AT = ASSIGNED_AT.plusSeconds(60);

    private final OrderAssignmentService orderService = mock();
    private final DeliveryAssignmentRepository assignmentRepository = mock();
    private final DeliveryProofService proofService = mock();
    private final AssignmentCashEntryService cashEntryService = mock();
    private final AssignmentDeliveryStateService stateService = mock();
    private final DeliveryAssignmentMapper assignmentMapper = mock();
    private final AssignmentSettlementService settlementService = mock();
    private final ApplicationEventPublisher eventPublisher = mock();
    private final AssignmentOrderStateSnapshot order = mock();
    private final ShipperDeliveryCompletionTransactionalService service =
            new ShipperDeliveryCompletionTransactionalService(
                    orderService,
                    assignmentRepository,
                    cashEntryService,
                    proofService,
                    stateService,
                    assignmentMapper,
                    settlementService,
                    eventPublisher
            );

    private DeliveryAssignment assignment;

    @BeforeEach
    void setUp() {
        assignment = DeliveryAssignment.createManually(ORDER_ID, SHIPPER_ID, ASSIGNED_AT);
        assignment.setId(ASSIGNMENT_ID);
        assignment.markPickedUp(DELIVERY_STARTED_AT);
        assignment.markDeliveryStarted(DELIVERY_STARTED_AT);
        when(order.status()).thenReturn(OrderStatus.IN_DELIVERY);
        when(stateService.lock(ORDER_ID, ASSIGNMENT_ID, SHIPPER_ID))
                .thenReturn(new LockedAssignmentDelivery(order, assignment));
    }

    @Test
    void complete_withoutDeliveryArrival_isRejected() {
        BusinessException error = assertThrows(BusinessException.class, this::complete);

        assertEquals(HttpStatus.CONFLICT, error.getHttpStatus());
        assertEquals(ErrorCode.DELIVERY_COMPLETION_NOT_ALLOWED, error.getCode());
        assertEquals(DeliveryAssignmentStatus.ACTIVE, assignment.getStatus());
        verifyNoInteractions(orderService, cashEntryService, proofService, settlementService, eventPublisher);
    }

    @Test
    void complete_afterDeliveryArrival_isRecorded() {
        assignment.markDeliveryArrived(Instant.now().minusSeconds(30));

        ShipperDeliveryCompletionResult result = complete();

        assertTrue(result.newlyCompleted());
        assertEquals(DeliveryAssignmentStatus.COMPLETED, assignment.getStatus());
        assertNotNull(assignment.getEndedAt());
        verify(orderService).markDelivered(ORDER_ID, assignment.getEndedAt());
        verify(settlementService).settle(any());
        verify(eventPublisher).publishEvent(any(DeliveryAssignmentUpdatedEvent.class));
    }

    private ShipperDeliveryCompletionResult complete() {
        return service.complete(ASSIGNMENT_ID, ORDER_ID, SHIPPER_ID, List.of());
    }
}
