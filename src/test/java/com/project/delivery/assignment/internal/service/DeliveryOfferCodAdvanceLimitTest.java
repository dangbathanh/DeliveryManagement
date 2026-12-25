package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.internal.entity.DeliveryAssignment;
import com.project.delivery.assignment.internal.entity.DeliveryOffer;
import com.project.delivery.assignment.internal.entity.OrderMatching;
import com.project.delivery.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.delivery.assignment.internal.repository.DeliveryOfferRepository;
import com.project.delivery.assignment.internal.repository.OrderMatchingRepository;
import com.project.delivery.commission.api.service.AssignmentCommissionService;
import com.project.delivery.core.constant.DeliveryOfferStatus;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.delivery.order.api.dto.response.ExpectedOrderCashFlowResponse;
import com.project.delivery.order.api.service.OrderAssignmentService;
import com.project.delivery.shipper.api.dto.response.ShipperAssignmentEligibilitySnapshot;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.api.model.ShipperOnlineStatus;
import com.project.delivery.shipper.api.service.ShipperAssignmentEligibilityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DeliveryOfferCodAdvanceLimitTest {

    private static final Long OFFER_ID = 1L;
    private static final Long ORDER_ID = 2L;
    private static final Long MATCHING_ID = 3L;
    private static final Long SHIPPER_ID = 4L;
    private static final Long ASSIGNMENT_ID = 5L;
    private static final long ADVANCE_AMOUNT = 300_000L;

    private final OrderAssignmentService orderService = mock();
    private final ShipperAssignmentEligibilityService eligibilityService = mock();
    private final OrderMatchingRepository matchingRepository = mock();
    private final DeliveryOfferRepository offerRepository = mock();
    private final DeliveryAssignmentRepository assignmentRepository = mock();
    private final ApplicationEventPublisher eventPublisher = mock();
    private final AssignmentCommissionService commissionService = mock();

    private final DeliveryOfferDecisionTransactionalService service =
            new DeliveryOfferDecisionTransactionalService(
                    orderService, eligibilityService, matchingRepository, offerRepository,
                    assignmentRepository, eventPublisher, commissionService);

    private DeliveryOffer offer;

    @BeforeEach
    void setUp() {
        Instant startedAt = Instant.now().minusSeconds(5);
        AssignmentOrderStateSnapshot order = mock();
        when(order.status()).thenReturn(OrderStatus.CREATED);
        when(order.grossShippingFee()).thenReturn(35_000L);
        when(order.currency()).thenReturn("VND");
        when(order.expectedCashFlow()).thenReturn(
                new ExpectedOrderCashFlowResponse(ADVANCE_AMOUNT, 0L, ADVANCE_AMOUNT, 35_000L, 0L));
        when(orderService.lockForAssignmentProcessing(ORDER_ID)).thenReturn(order);

        OrderMatching matching = OrderMatching.start(ORDER_ID, startedAt, startedAt.plusSeconds(1_800));
        matching.setId(MATCHING_ID);
        when(matchingRepository.findByOrderId(ORDER_ID)).thenReturn(Optional.of(matching));

        offer = DeliveryOffer.create(
                MATCHING_ID, ORDER_ID, SHIPPER_ID, 100, startedAt, startedAt, startedAt.plusSeconds(23));
        offer.setId(OFFER_ID);
        when(offerRepository.findByIdAndShipperId(OFFER_ID, SHIPPER_ID)).thenReturn(Optional.of(offer));

        when(assignmentRepository.saveAndFlush(any(DeliveryAssignment.class))).thenAnswer(call -> {
            DeliveryAssignment assignment = call.getArgument(0);
            assignment.setId(ASSIGNMENT_ID);
            return assignment;
        });
    }

    @Test
    void accept_whenAdvanceExceedsLimit_isRejectedAndOfferStaysPending() {
        givenShipperLimit(ADVANCE_AMOUNT - 1);

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.accept(OFFER_ID, ORDER_ID, SHIPPER_ID)
        );

        assertEquals(HttpStatus.CONFLICT, error.getHttpStatus());
        assertEquals(ErrorCode.DELIVERY_OFFER_COD_ADVANCE_LIMIT_EXCEEDED, error.getCode());
        assertEquals(DeliveryOfferStatus.PENDING, offer.getStatus());
        verify(assignmentRepository, never()).saveAndFlush(any());
        verifyNoInteractions(commissionService, eventPublisher);
    }

    @Test
    void accept_whenAdvanceEqualsLimit_createsAssignment() {
        givenShipperLimit(ADVANCE_AMOUNT);

        assertEquals(Optional.of(ASSIGNMENT_ID), service.accept(OFFER_ID, ORDER_ID, SHIPPER_ID));
        assertEquals(DeliveryOfferStatus.ACCEPTED, offer.getStatus());
    }

    private void givenShipperLimit(long limit) {
        when(eligibilityService.lockForAssignment(SHIPPER_ID)).thenReturn(
                new ShipperAssignmentEligibilitySnapshot(
                        SHIPPER_ID,
                        ShipperAccessStatus.ACTIVE,
                        ShipperOnboardingStatus.APPROVED,
                        ShipperOnlineStatus.ONLINE,
                        limit
                ));
    }
}
