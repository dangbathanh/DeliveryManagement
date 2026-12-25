package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.api.event.DeliveryOfferCancelledEvent;
import com.project.delivery.assignment.internal.entity.DeliveryAssignment;
import com.project.delivery.assignment.internal.entity.DeliveryOffer;
import com.project.delivery.assignment.internal.entity.OrderMatching;
import com.project.delivery.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.delivery.assignment.internal.repository.DeliveryOfferRepository;
import com.project.delivery.assignment.internal.repository.OrderMatchingRepository;
import com.project.delivery.commission.api.service.AssignmentCommissionService;
import com.project.delivery.core.constant.DeliveryOfferStatus;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.delivery.order.api.service.OrderAssignmentService;
import com.project.delivery.shipper.api.dto.response.ShipperAssignmentEligibilitySnapshot;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.api.model.ShipperOnlineStatus;
import com.project.delivery.shipper.api.service.ShipperAssignmentEligibilityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeliveryOfferCancellationTest {

    private static final Long OFFER_ID = 1L;
    private static final Long ORDER_ID = 2L;
    private static final Long MATCHING_ID = 3L;
    private static final Long OFFERED_SHIPPER_ID = 4L;
    private static final Long TARGET_SHIPPER_ID = 5L;

    @Mock
    private OrderMatchingRepository matchingRepository;

    @Mock
    private DeliveryOfferRepository offerRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private OrderMatching matching;
    private DeliveryOffer offer;

    @BeforeEach
    void setUp() {
        Instant startedAt = Instant.now().minusSeconds(5);

        matching = OrderMatching.start(ORDER_ID, startedAt, startedAt.plusSeconds(1_800));
        matching.setId(MATCHING_ID);

        offer = DeliveryOffer.create(
                MATCHING_ID, ORDER_ID, OFFERED_SHIPPER_ID, 100, startedAt, startedAt, startedAt.plusSeconds(23));
        offer.setId(OFFER_ID);
    }

    @Test
    void orderCancellation_withPendingOffer_notifiesOfferedShipper() {
        Instant cancelledAt = Instant.now();
        when(matchingRepository.findByOrderIdForUpdate(ORDER_ID)).thenReturn(Optional.of(matching));
        when(offerRepository.findByMatchingIdAndStatusForUpdate(MATCHING_ID, DeliveryOfferStatus.PENDING))
                .thenReturn(Optional.of(offer));

        participant().participateInCancellation(ORDER_ID, cancelledAt);

        assertEquals(DeliveryOfferStatus.CANCELLED, offer.getStatus());
        verify(eventPublisher).publishEvent(
                new DeliveryOfferCancelledEvent(OFFER_ID, ORDER_ID, OFFERED_SHIPPER_ID, cancelledAt));
    }

    @Test
    void orderCancellation_withoutPendingOffer_publishesNothing() {
        when(matchingRepository.findByOrderIdForUpdate(ORDER_ID)).thenReturn(Optional.of(matching));
        when(offerRepository.findByMatchingIdAndStatusForUpdate(MATCHING_ID, DeliveryOfferStatus.PENDING))
                .thenReturn(Optional.empty());

        participant().participateInCancellation(ORDER_ID, Instant.now());

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void manualAssignment_withPendingOffer_notifiesOfferedShipper() {
        OrderAssignmentService orderService = mock();
        ShipperAssignmentEligibilityService eligibilityService = mock();
        DeliveryAssignmentRepository assignmentRepository = mock();
        AssignmentOrderStateSnapshot order = mock();
        when(order.status()).thenReturn(OrderStatus.CREATED);
        when(orderService.lockForAssignmentProcessing(ORDER_ID)).thenReturn(order);
        when(eligibilityService.lockForAssignment(TARGET_SHIPPER_ID)).thenReturn(
                new ShipperAssignmentEligibilitySnapshot(
                        TARGET_SHIPPER_ID,
                        ShipperAccessStatus.ACTIVE,
                        ShipperOnboardingStatus.APPROVED,
                        ShipperOnlineStatus.OFFLINE,
                        0L
                ));
        when(matchingRepository.findByOrderId(ORDER_ID)).thenReturn(Optional.of(matching));
        when(offerRepository.findByOrderIdAndStatus(ORDER_ID, DeliveryOfferStatus.PENDING))
                .thenReturn(Optional.of(offer));
        when(assignmentRepository.saveAndFlush(any(DeliveryAssignment.class)))
                .thenAnswer(call -> call.getArgument(0));

        new AdminManualAssignmentTransactionalService(
                orderService,
                eligibilityService,
                matchingRepository,
                offerRepository,
                assignmentRepository,
                eventPublisher,
                mock(AssignmentCommissionService.class),
                mock(OrderMatchingInitializationService.class)
        ).assign(ORDER_ID, TARGET_SHIPPER_ID, null);

        assertEquals(DeliveryOfferStatus.CANCELLED, offer.getStatus());
        verify(eventPublisher).publishEvent(new DeliveryOfferCancelledEvent(
                OFFER_ID, ORDER_ID, OFFERED_SHIPPER_ID, offer.getRespondedAt()));
    }

    private AssignmentOrderCancellationParticipant participant() {
        return new AssignmentOrderCancellationParticipant(matchingRepository, offerRepository, eventPublisher);
    }
}
