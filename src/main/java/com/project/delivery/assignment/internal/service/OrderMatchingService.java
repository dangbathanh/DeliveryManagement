package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.internal.config.AssignmentMatchingProperties;
import com.project.delivery.assignment.internal.model.MatchingAttemptContext;
import com.project.delivery.assignment.internal.model.MatchingResult;
import com.project.delivery.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.delivery.assignment.internal.repository.DeliveryOfferRepository;
import com.project.delivery.assignment.internal.repository.OrderMatchingRepository;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.location.api.model.NearbyShipperLocation;
import com.project.delivery.location.api.service.NearbyShipperLocationQueryService;
import com.project.delivery.routing.api.model.RoutePoint;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderMatchingService {

    private final NearbyShipperLocationQueryService
            locationQueryService;

    private final OrderMatchingRepository matchingRepository;
    private final DeliveryOfferRepository offerRepository;
    private final DeliveryAssignmentRepository assignmentRepository;

    private final ShipperCandidateSelector candidateSelector;
    private final OrderMatchingTransactionalService transactionalService;
    private final AssignmentMatchingProperties properties;

    public MatchingResult processByOrderId(Long orderId) {
        if (orderId == null || orderId <= 0) {
            throw new IllegalArgumentException(
                    "Order ID must be greater than zero"
            );
        }

        return matchingRepository.findByOrderId(orderId)
                .map(matching -> process(matching.getId(), orderId))
                .orElse(MatchingResult.SKIPPED);
    }

    public MatchingResult process(Long matchingId, Long orderId) {
        if (matchingId == null || matchingId <= 0) {
            throw new IllegalArgumentException(
                    "Matching ID must be greater than zero"
            );
        }

        Optional<MatchingAttemptContext> prepared =
                transactionalService.prepare(
                        matchingId,
                        orderId,
                        Instant.now()
                );

        if (prepared.isEmpty()) {
            return MatchingResult.SKIPPED;
        }

        MatchingAttemptContext attempt = prepared.get();

        RoutePoint pickup = new RoutePoint(
                attempt.pickupLatitude(),
                attempt.pickupLongitude()
        );

        List<NearbyShipperLocation> nearbyCandidates =
                locationQueryService.findNearby(
                        pickup,
                        properties.getRadiusKilometers(),
                        properties.getCandidateLimit()
                );

        List<NearbyShipperLocation> candidates =
                excludePreviouslyTried(
                        attempt,
                        nearbyCandidates
                );

        for (NearbyShipperLocation candidate : candidates) {
            MatchingResult result;

            try {
                result = transactionalService.tryCreateOffer(
                        attempt,
                        candidate,
                        Instant.now()
                );
            } catch (DataIntegrityViolationException exception) {
                result = transactionalService.resolveOfferInsertConflict(
                        attempt.orderId(),
                        candidate.shipperId()
                );

                if (result == MatchingResult.SKIPPED) {
                    throw exception;
                }
            }

            if (result == MatchingResult.CANDIDATE_UNAVAILABLE) {
                continue;
            }

            return result;
        }

        return transactionalService.scheduleRetry(
                matchingId,
                orderId,
                Instant.now()
        );
    }

    private List<NearbyShipperLocation>
    excludePreviouslyTried(
            MatchingAttemptContext attempt,
            List<NearbyShipperLocation> candidates
    ) {
        if (candidates.isEmpty()) {
            return List.of();
        }

        Set<Long> shipperIds = candidates.stream()
                .map(NearbyShipperLocation::shipperId)
                .collect(Collectors.toUnmodifiableSet());

        Set<Long> excluded = new HashSet<>();

        excluded.addAll(
                offerRepository.findOfferedShipperIdsInWindow(
                        attempt.matchingId(),
                        shipperIds,
                        attempt.searchStartedAt()
                )
        );

        excluded.addAll(
                assignmentRepository.findCancelledShipperIdsInWindow(
                        attempt.orderId(),
                        shipperIds,
                        DeliveryAssignmentStatus.CANCELLED,
                        attempt.searchStartedAt()
                )
        );

        return candidateSelector.selectAvailable(
                candidates,
                Set.copyOf(excluded)
        );
    }

}