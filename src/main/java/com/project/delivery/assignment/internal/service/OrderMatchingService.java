package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.internal.config.AssignmentMatchingProperties;
import com.project.delivery.assignment.internal.model.MatchingAttemptContext;
import com.project.delivery.assignment.internal.model.MatchingResult;
import com.project.delivery.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.delivery.assignment.internal.repository.DeliveryOfferRepository;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.location.api.model.NearbyShipperLocation;
import com.project.delivery.location.api.service.NearbyShipperLocationQueryService;
import com.project.delivery.routing.api.model.RoutePoint;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderMatchingService {

    private final NearbyShipperLocationQueryService locationQueryService;
    private final DeliveryOfferRepository offerRepository;
    private final DeliveryAssignmentRepository assignmentRepository;
    private final OrderMatchingTransactionalService transactionalService;
    private final AssignmentMatchingProperties properties;

    public void process(Long orderId) {
        transactionalService.prepare(orderId).ifPresent(this::offerToNearestShipper);
    }

    private void offerToNearestShipper(MatchingAttemptContext attempt) {
        for (NearbyShipperLocation candidate : findCandidates(attempt)) {
            MatchingResult result = transactionalService.tryCreateOffer(attempt, candidate);

            if (result != MatchingResult.CANDIDATE_UNAVAILABLE) {
                return;
            }
        }

        transactionalService.scheduleRetry(attempt.orderId());
    }

    private List<NearbyShipperLocation> findCandidates(MatchingAttemptContext attempt) {
        List<NearbyShipperLocation> nearby = locationQueryService.findNearby(
                new RoutePoint(attempt.pickupLatitude(), attempt.pickupLongitude()),
                properties.getRadiusKilometers(),
                properties.getCandidateLimit()
        );

        if (nearby.isEmpty()) {
            return List.of();
        }

        Set<Long> tried = findPreviouslyTried(attempt, nearby);

        return nearby.stream()
                .filter(candidate -> !tried.contains(candidate.shipperId()))
                .toList();
    }

    private Set<Long> findPreviouslyTried(MatchingAttemptContext attempt, List<NearbyShipperLocation> nearby) {
        Set<Long> shipperIds = nearby.stream()
                .map(NearbyShipperLocation::shipperId)
                .collect(Collectors.toUnmodifiableSet());

        Set<Long> tried = new HashSet<>(offerRepository.findOfferedShipperIdsInWindow(
                attempt.matchingId(),
                shipperIds,
                attempt.searchStartedAt()
        ));
        tried.addAll(assignmentRepository.findCancelledShipperIdsInWindow(
                attempt.orderId(),
                shipperIds,
                DeliveryAssignmentStatus.CANCELLED,
                attempt.searchStartedAt()
        ));

        return tried;
    }
}
