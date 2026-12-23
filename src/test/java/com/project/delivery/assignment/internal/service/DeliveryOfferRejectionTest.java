package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.api.event.OrderMatchingExhaustedEvent;
import com.project.delivery.assignment.internal.entity.DeliveryOffer;
import com.project.delivery.assignment.internal.entity.OrderMatching;
import com.project.delivery.assignment.internal.event.DeliveryOfferRejectedEvent;
import com.project.delivery.assignment.internal.repository.DeliveryOfferRepository;
import com.project.delivery.assignment.internal.repository.OrderMatchingRepository;
import com.project.delivery.core.constant.DeliveryOfferStatus;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.delivery.order.api.service.OrderAssignmentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeliveryOfferRejectionTest {

    private static final Long OFFER_ID = 1L;
    private static final Long ORDER_ID = 2L;
    private static final Long MATCHING_ID = 3L;
    private static final Long SHIPPER_ID = 4L;

    @Mock
    private OrderAssignmentService orderService;

    @Mock
    private OrderMatchingRepository matchingRepository;

    @Mock
    private DeliveryOfferRepository offerRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private DeliveryOfferDecisionTransactionalService decisionService;

    @Test
    void reject_beforeSearchDeadline_requestsNextSearch() {
        Instant startedAt = Instant.now().minusSeconds(5);
        DeliveryOffer offer = givenPendingOffer(startedAt, startedAt.plusSeconds(1_800));

        decisionService.reject(OFFER_ID, ORDER_ID, MATCHING_ID, SHIPPER_ID);

        assertEquals(DeliveryOfferStatus.REJECTED, offer.getStatus());
        verify(eventPublisher).publishEvent(new DeliveryOfferRejectedEvent(MATCHING_ID, ORDER_ID));
    }

    @Test
    void reject_afterSearchDeadline_exhaustsWithoutNextSearch() {
        Instant startedAt = Instant.now().minusSeconds(60);
        givenPendingOffer(startedAt, startedAt.plusSeconds(30));

        decisionService.reject(OFFER_ID, ORDER_ID, MATCHING_ID, SHIPPER_ID);

        verify(eventPublisher).publishEvent(any(OrderMatchingExhaustedEvent.class));
        verify(eventPublisher, never()).publishEvent(any(DeliveryOfferRejectedEvent.class));
    }

    @Test
    void listener_searchesAgainAndDoesNotPropagateFailure() {
        OrderMatchingService matchingService = mock();
        OrderMatchingEventListener listener = new OrderMatchingEventListener(matchingService);
        doThrow(new IllegalStateException("Redis unavailable"))
                .when(matchingService).process(MATCHING_ID, ORDER_ID);

        assertDoesNotThrow(() ->
                listener.processRejectedOffer(new DeliveryOfferRejectedEvent(MATCHING_ID, ORDER_ID)));

        verify(matchingService).process(MATCHING_ID, ORDER_ID);
    }

    private DeliveryOffer givenPendingOffer(Instant startedAt, Instant deadlineAt) {
        AssignmentOrderStateSnapshot order = mock();
        when(order.status()).thenReturn(OrderStatus.CREATED);
        when(orderService.lockForAssignmentProcessing(ORDER_ID)).thenReturn(order);

        OrderMatching matching = OrderMatching.start(ORDER_ID, startedAt, deadlineAt);
        matching.setId(MATCHING_ID);
        when(matchingRepository.findByIdForUpdate(MATCHING_ID)).thenReturn(Optional.of(matching));

        DeliveryOffer offer = DeliveryOffer.create(
                MATCHING_ID, ORDER_ID, SHIPPER_ID, 100, startedAt, startedAt, startedAt.plusSeconds(23));
        offer.setId(OFFER_ID);
        when(offerRepository.findByIdAndShipperIdForUpdate(OFFER_ID, SHIPPER_ID)).thenReturn(Optional.of(offer));
        return offer;
    }
}
