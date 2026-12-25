package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.api.event.DeliveryOfferCreatedEvent;
import com.project.delivery.assignment.api.event.OrderMatchingExhaustedEvent;
import com.project.delivery.assignment.internal.config.AssignmentMatchingProperties;
import com.project.delivery.assignment.internal.entity.DeliveryOffer;
import com.project.delivery.assignment.internal.entity.OrderMatching;
import com.project.delivery.assignment.internal.model.MatchingAttemptContext;
import com.project.delivery.assignment.internal.model.MatchingResult;
import com.project.delivery.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.delivery.assignment.internal.repository.DeliveryOfferRepository;
import com.project.delivery.assignment.internal.repository.OrderMatchingRepository;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.core.constant.DeliveryOfferStatus;
import com.project.delivery.core.constant.OrderMatchingStatus;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.location.api.model.NearbyShipperLocation;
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
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OrderMatchingTransactionalServiceTest {

    private static final Long MATCHING_ID = 10L;
    private static final Long ORDER_ID = 20L;
    private static final Long SHIPPER_ID = 30L;
    private static final long ADVANCE_AMOUNT = 300_000L;

    private final OrderAssignmentService orderService = mock();
    private final ShipperAssignmentEligibilityService shipperService = mock();
    private final OrderMatchingRepository matchingRepository = mock();
    private final DeliveryOfferRepository offerRepository = mock();
    private final DeliveryAssignmentRepository assignmentRepository = mock();
    private final ApplicationEventPublisher eventPublisher = mock();
    private final AssignmentOrderStateSnapshot order = mock();

    private OrderMatchingTransactionalService service;

    @BeforeEach
    void setUp() {
        AssignmentMatchingProperties properties = new AssignmentMatchingProperties();
        properties.setRetryDelay(Duration.ofSeconds(15));
        service = new OrderMatchingTransactionalService(
                orderService, shipperService, matchingRepository, offerRepository,
                assignmentRepository, properties, eventPublisher);

        when(order.orderId()).thenReturn(ORDER_ID);
        when(order.status()).thenReturn(OrderStatus.CREATED);
        when(order.expectedCashFlow()).thenReturn(
                new ExpectedOrderCashFlowResponse(ADVANCE_AMOUNT, 0L, ADVANCE_AMOUNT, 35_000L, 0L));
        when(orderService.lockForAssignmentProcessing(ORDER_ID)).thenReturn(order);
        when(offerRepository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
        givenShipper(ShipperOnlineStatus.ONLINE);
    }

    @Test
    void prepare_whenOfferExpired_rejectsItAndKeepsSearching() {
        Instant startedAt = Instant.now().minusSeconds(60);
        OrderMatching matching = givenMatching(startedAt, startedAt.plusSeconds(1_800));
        DeliveryOffer offer = givenPendingOffer(startedAt, startedAt.plusSeconds(23));

        Optional<MatchingAttemptContext> attempt = service.prepare(ORDER_ID);

        assertEquals(DeliveryOfferStatus.REJECTED, offer.getStatus());
        assertEquals(startedAt, attempt.orElseThrow().searchStartedAt());
        assertEquals(OrderMatchingStatus.OFFERING, matching.getStatus());
    }

    @Test
    void prepare_afterDeadline_rejectsOfferAndExhaustsMatching() {
        Instant startedAt = Instant.now().minusSeconds(60);
        OrderMatching matching = givenMatching(startedAt, startedAt.plusSeconds(30));
        DeliveryOffer offer = givenPendingOffer(startedAt, startedAt.plusSeconds(23));

        assertTrue(service.prepare(ORDER_ID).isEmpty());

        assertEquals(DeliveryOfferStatus.REJECTED, offer.getStatus());
        assertEquals(OrderMatchingStatus.EXHAUSTED, matching.getStatus());
        verify(eventPublisher).publishEvent(any(OrderMatchingExhaustedEvent.class));
    }

    @Test
    void prepare_whenNotDue_doesNothing() {
        Instant startedAt = Instant.now().minusSeconds(60);
        OrderMatching matching = givenMatching(startedAt, startedAt.plusSeconds(1_800));
        matching.scheduleNext(Instant.now().plusSeconds(60));

        assertTrue(service.prepare(ORDER_ID).isEmpty());

        verifyNoInteractions(offerRepository, eventPublisher);
    }

    @Test
    void prepare_whenOrderLeftCreatedButMatchingIsOffering_throws() {
        Instant startedAt = Instant.now().minusSeconds(60);
        givenMatching(startedAt, startedAt.plusSeconds(1_800));
        when(order.status()).thenReturn(OrderStatus.CANCELLED);

        assertThrows(IllegalStateException.class, () -> service.prepare(ORDER_ID));
    }

    @Test
    void tryCreateOffer_createsOfferAndWaitsUntilItExpires() {
        Instant startedAt = Instant.now().minusSeconds(60);
        OrderMatching matching = givenMatching(startedAt, startedAt.plusSeconds(1_800));

        assertEquals(MatchingResult.OFFER_CREATED, service.tryCreateOffer(attempt(startedAt), candidate()));

        ArgumentCaptor<DeliveryOffer> saved = ArgumentCaptor.forClass(DeliveryOffer.class);
        verify(offerRepository).saveAndFlush(saved.capture());
        assertEquals(SHIPPER_ID, saved.getValue().getShipperId());
        assertEquals(saved.getValue().getExpiresAt(), matching.getNextAttemptAt());
        verify(eventPublisher).publishEvent(any(DeliveryOfferCreatedEvent.class));
    }

    @Test
    void tryCreateOffer_whenSearchWindowWasReopened_stops() {
        Instant startedAt = Instant.now().minusSeconds(60);
        givenMatching(startedAt, startedAt.plusSeconds(1_800));

        assertStopped(attempt(startedAt.minusSeconds(600)));
    }

    @Test
    void tryCreateOffer_whenOrderAlreadyHasPendingOffer_stops() {
        Instant startedAt = Instant.now().minusSeconds(60);
        givenMatching(startedAt, startedAt.plusSeconds(1_800));
        when(offerRepository.existsByOrderIdAndStatus(ORDER_ID, DeliveryOfferStatus.PENDING)).thenReturn(true);

        assertStopped(attempt(startedAt));
    }

    @Test
    void tryCreateOffer_afterDeadline_stopsWithoutExhausting() {
        Instant startedAt = Instant.now().minusSeconds(60);
        OrderMatching matching = givenMatching(startedAt, startedAt.plusSeconds(30));

        assertStopped(attempt(startedAt));
        assertEquals(OrderMatchingStatus.OFFERING, matching.getStatus());
    }

    @Test
    void tryCreateOffer_whenShipperIsOfflineOrBusy_reportsCandidateUnavailable() {
        Instant startedAt = Instant.now().minusSeconds(60);
        givenMatching(startedAt, startedAt.plusSeconds(1_800));

        givenShipper(ShipperOnlineStatus.OFFLINE);
        assertEquals(MatchingResult.CANDIDATE_UNAVAILABLE, service.tryCreateOffer(attempt(startedAt), candidate()));

        givenShipper(ShipperOnlineStatus.ONLINE);
        when(assignmentRepository.existsByShipperIdAndStatus(SHIPPER_ID, DeliveryAssignmentStatus.ACTIVE))
                .thenReturn(true);
        assertEquals(MatchingResult.CANDIDATE_UNAVAILABLE, service.tryCreateOffer(attempt(startedAt), candidate()));

        verify(offerRepository, never()).saveAndFlush(any());
    }

    @Test
    void tryCreateOffer_whenAdvanceExceedsShipperLimit_reportsCandidateUnavailable() {
        Instant startedAt = Instant.now().minusSeconds(60);
        givenMatching(startedAt, startedAt.plusSeconds(1_800));
        givenShipper(ShipperOnlineStatus.ONLINE, ADVANCE_AMOUNT - 1);

        assertEquals(MatchingResult.CANDIDATE_UNAVAILABLE, service.tryCreateOffer(attempt(startedAt), candidate()));

        verify(offerRepository, never()).saveAndFlush(any());
    }

    @Test
    void scheduleRetry_neverGoesPastSearchDeadline() {
        Instant startedAt = Instant.now().minusSeconds(60);
        OrderMatching matching = givenMatching(startedAt, startedAt.plusSeconds(62));

        service.scheduleRetry(ORDER_ID);

        assertEquals(matching.getSearchDeadlineAt(), matching.getNextAttemptAt());
    }

    private void assertStopped(MatchingAttemptContext attempt) {
        assertEquals(MatchingResult.STOPPED, service.tryCreateOffer(attempt, candidate()));
        verify(offerRepository, never()).saveAndFlush(any());
    }

    private OrderMatching givenMatching(Instant startedAt, Instant deadlineAt) {
        OrderMatching matching = OrderMatching.start(ORDER_ID, startedAt, deadlineAt);
        matching.setId(MATCHING_ID);
        when(matchingRepository.findByOrderId(ORDER_ID)).thenReturn(Optional.of(matching));
        return matching;
    }

    private DeliveryOffer givenPendingOffer(Instant offeredAt, Instant expiresAt) {
        DeliveryOffer offer = DeliveryOffer.create(
                MATCHING_ID, ORDER_ID, SHIPPER_ID, 100, offeredAt, offeredAt, expiresAt);
        when(offerRepository.findByOrderIdAndStatus(ORDER_ID, DeliveryOfferStatus.PENDING))
                .thenReturn(Optional.of(offer));
        return offer;
    }

    private void givenShipper(ShipperOnlineStatus onlineStatus) {
        givenShipper(onlineStatus, ADVANCE_AMOUNT);
    }

    private void givenShipper(ShipperOnlineStatus onlineStatus, long codAdvanceLimit) {
        when(shipperService.lockForAssignment(SHIPPER_ID)).thenReturn(new ShipperAssignmentEligibilitySnapshot(
                SHIPPER_ID, ShipperAccessStatus.ACTIVE, ShipperOnboardingStatus.APPROVED, onlineStatus,
                codAdvanceLimit));
    }

    private static MatchingAttemptContext attempt(Instant searchStartedAt) {
        return new MatchingAttemptContext(MATCHING_ID, ORDER_ID, BigDecimal.TEN, BigDecimal.TEN, searchStartedAt);
    }

    private static NearbyShipperLocation candidate() {
        return new NearbyShipperLocation(SHIPPER_ID, BigDecimal.TEN, BigDecimal.TEN, 100, Instant.now());
    }
}
