package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.internal.config.AssignmentMatchingProperties;
import com.project.delivery.assignment.internal.model.MatchingAttemptContext;
import com.project.delivery.assignment.internal.model.MatchingResult;
import com.project.delivery.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.delivery.assignment.internal.repository.DeliveryOfferRepository;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.location.api.model.NearbyShipperLocation;
import com.project.delivery.location.api.service.NearbyShipperLocationQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderMatchingServiceTest {

    private static final Long MATCHING_ID = 10L;
    private static final Long ORDER_ID = 20L;
    private static final Instant STARTED_AT = Instant.parse("2026-12-22T00:00:00Z");
    private static final MatchingAttemptContext ATTEMPT = new MatchingAttemptContext(
            MATCHING_ID, ORDER_ID, BigDecimal.TEN, BigDecimal.TEN, STARTED_AT);
    private static final NearbyShipperLocation FIRST = candidate(1L, 100);
    private static final NearbyShipperLocation SECOND = candidate(2L, 200);
    private static final NearbyShipperLocation THIRD = candidate(3L, 300);

    @Mock
    private NearbyShipperLocationQueryService locationQueryService;

    @Mock
    private DeliveryOfferRepository offerRepository;

    @Mock
    private DeliveryAssignmentRepository assignmentRepository;

    @Mock
    private OrderMatchingTransactionalService transactionalService;

    private OrderMatchingService service;

    @BeforeEach
    void setUp() {
        AssignmentMatchingProperties properties = new AssignmentMatchingProperties();
        properties.setRadiusKilometers(2);
        properties.setCandidateLimit(50);
        service = new OrderMatchingService(
                locationQueryService, offerRepository, assignmentRepository,
                new ShipperCandidateSelector(), transactionalService, properties);

        when(transactionalService.prepare(ORDER_ID)).thenReturn(Optional.of(ATTEMPT));
        when(locationQueryService.findNearby(any(), anyDouble(), anyInt()))
                .thenReturn(List.of(FIRST, SECOND, THIRD));
    }

    @Test
    void process_skipsShippersAlreadyOfferedOrCancelledForThisOrder() {
        Set<Long> shipperIds = Set.of(1L, 2L, 3L);
        when(offerRepository.findOfferedShipperIdsInWindow(MATCHING_ID, shipperIds, STARTED_AT))
                .thenReturn(List.of(1L));
        when(assignmentRepository.findCancelledShipperIdsInWindow(
                ORDER_ID, shipperIds, DeliveryAssignmentStatus.CANCELLED, STARTED_AT))
                .thenReturn(List.of(2L));
        when(transactionalService.tryCreateOffer(ATTEMPT, THIRD))
                .thenReturn(MatchingResult.OFFER_CREATED);

        service.process(ORDER_ID);

        verify(transactionalService).tryCreateOffer(ATTEMPT, THIRD);
        verify(transactionalService, never()).tryCreateOffer(ATTEMPT, FIRST);
        verify(transactionalService, never()).tryCreateOffer(ATTEMPT, SECOND);
    }

    @Test
    void process_whenBusyShipperIsStillNearby_offersToNextCandidate() {
        when(transactionalService.tryCreateOffer(ATTEMPT, FIRST))
                .thenReturn(MatchingResult.CANDIDATE_UNAVAILABLE);
        when(transactionalService.tryCreateOffer(ATTEMPT, SECOND))
                .thenReturn(MatchingResult.OFFER_CREATED);

        service.process(ORDER_ID);

        verify(transactionalService).tryCreateOffer(ATTEMPT, SECOND);
        verify(transactionalService, never()).tryCreateOffer(ATTEMPT, THIRD);
        verify(transactionalService, never()).scheduleRetry(any());
    }

    @Test
    void process_whenNoCandidateIsAvailable_schedulesRetry() {
        when(transactionalService.tryCreateOffer(any(), any()))
                .thenReturn(MatchingResult.CANDIDATE_UNAVAILABLE);

        service.process(ORDER_ID);

        verify(transactionalService, times(3)).tryCreateOffer(any(), any());
        verify(transactionalService).scheduleRetry(ORDER_ID);
    }

    @Test
    void process_whenSearchStopped_doesNotScheduleRetry() {
        when(transactionalService.tryCreateOffer(ATTEMPT, FIRST)).thenReturn(MatchingResult.STOPPED);

        service.process(ORDER_ID);

        verify(transactionalService, never()).tryCreateOffer(ATTEMPT, SECOND);
        verify(transactionalService, never()).scheduleRetry(any());
    }

    private static NearbyShipperLocation candidate(Long shipperId, double distanceMeters) {
        return new NearbyShipperLocation(
                shipperId, BigDecimal.TEN, BigDecimal.TEN, distanceMeters, STARTED_AT);
    }
}
