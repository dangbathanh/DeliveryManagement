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
import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.core.constant.DeliveryOfferStatus;
import com.project.delivery.core.constant.OrderMatchingStatus;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.location.api.model.NearbyShipperLocation;
import com.project.delivery.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.delivery.order.api.service.OrderAssignmentService;
import com.project.delivery.shipper.api.dto.response.ShipperAssignmentEligibilitySnapshot;
import com.project.delivery.shipper.api.service.ShipperAssignmentEligibilityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderMatchingTransactionalService {

    private final OrderAssignmentService orderService;
    private final ShipperAssignmentEligibilityService shipperEligibilityService;
    private final OrderMatchingRepository matchingRepository;
    private final DeliveryOfferRepository offerRepository;
    private final DeliveryAssignmentRepository assignmentRepository;
    private final AssignmentMatchingProperties properties;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public Optional<MatchingAttemptContext> prepare(Long orderId) {
        AssignmentOrderStateSnapshot order = orderService.lockForAssignmentProcessing(orderId);
        OrderMatching matching = loadMatching(orderId);
        Instant now = Instant.now();

        if (!matching.isDueAt(now)) {
            return Optional.empty();
        }

        requireCreatedOrder(order);

        Optional<DeliveryOffer> pendingOffer =
                offerRepository.findByOrderIdAndStatus(orderId, DeliveryOfferStatus.PENDING);

        if (pendingOffer.isPresent()) {
            DeliveryOffer offer = pendingOffer.get();

            if (!offer.isExpiredAt(now)) {
                matching.scheduleNext(offer.getExpiresAt());
                return Optional.empty();
            }

            offer.reject(now);
        }

        if (matching.isDeadlineReachedAt(now)) {
            exhaustAndPublish(matching, order, now);
            return Optional.empty();
        }

        return Optional.of(new MatchingAttemptContext(
                matching.getId(),
                orderId,
                order.pickupLatitude(),
                order.pickupLongitude(),
                matching.getSearchStartedAt()
        ));
    }

    @Transactional
    public MatchingResult tryCreateOffer(MatchingAttemptContext attempt, NearbyShipperLocation candidate) {
        AssignmentOrderStateSnapshot order = orderService.lockForAssignmentProcessing(attempt.orderId());
        ShipperAssignmentEligibilitySnapshot shipper =
                shipperEligibilityService.lockForAssignment(candidate.shipperId());
        OrderMatching matching = loadMatching(attempt.orderId());
        Instant now = Instant.now();

        if (!isStillSearching(matching, attempt, now)) {
            return MatchingResult.STOPPED;
        }

        requireCreatedOrder(order);

        if (!shipper.eligibleForNewAssignment() || isShipperBusy(candidate.shipperId())) {
            return MatchingResult.CANDIDATE_UNAVAILABLE;
        }

        DeliveryOffer offer = offerRepository.saveAndFlush(DeliveryOffer.create(
                matching.getId(),
                order.orderId(),
                candidate.shipperId(),
                toPickupDistanceMeters(candidate.distanceMeters()),
                candidate.locationUpdatedAt(),
                now,
                offerExpiry(matching, now)
        ));

        matching.scheduleNext(offer.getExpiresAt());

        log.info(
                "Delivery offer created offerId={} orderId={} shipperId={}",
                offer.getId(),
                offer.getOrderId(),
                offer.getShipperId()
        );

        eventPublisher.publishEvent(new DeliveryOfferCreatedEvent(
                offer.getId(),
                offer.getOrderId(),
                order.orderCode(),
                offer.getShipperId(),
                offer.getDisplayExpiresAt(),
                now
        ));

        return MatchingResult.OFFER_CREATED;
    }

    @Transactional
    public void scheduleRetry(Long orderId) {
        orderService.lockForAssignmentProcessing(orderId);
        OrderMatching matching = loadMatching(orderId);

        if (matching.getStatus() != OrderMatchingStatus.OFFERING || hasPendingOffer(orderId)) {
            return;
        }

        matching.scheduleNext(Instant.now().plus(properties.getRetryDelay()));
    }

    private boolean isStillSearching(OrderMatching matching, MatchingAttemptContext attempt, Instant now) {
        return matching.getStatus() == OrderMatchingStatus.OFFERING
                && matching.getSearchStartedAt().equals(attempt.searchStartedAt())
                && !matching.isDeadlineReachedAt(now)
                && !hasPendingOffer(attempt.orderId());
    }

    private boolean hasPendingOffer(Long orderId) {
        return offerRepository.existsByOrderIdAndStatus(orderId, DeliveryOfferStatus.PENDING);
    }

    private boolean isShipperBusy(Long shipperId) {
        return assignmentRepository.existsByShipperIdAndStatus(shipperId, DeliveryAssignmentStatus.ACTIVE)
                || offerRepository.existsByShipperIdAndStatus(shipperId, DeliveryOfferStatus.PENDING);
    }

    private void requireCreatedOrder(AssignmentOrderStateSnapshot order) {
        if (order.status() != OrderStatus.CREATED) {
            throw new IllegalStateException("OFFERING Matching belongs to Order status " + order.status());
        }
    }

    private OrderMatching loadMatching(Long orderId) {
        return matchingRepository.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalStateException("Order " + orderId + " has no Matching"));
    }

    private Instant offerExpiry(OrderMatching matching, Instant offeredAt) {
        Instant expiresAt = offeredAt
                .plus(BaseConstant.DELIVERY_OFFER_TTL)
                .plus(BaseConstant.DELIVERY_OFFER_GRACE_PERIOD);

        return expiresAt.isBefore(matching.getSearchDeadlineAt()) ? expiresAt : matching.getSearchDeadlineAt();
    }

    private long toPickupDistanceMeters(double distanceMeters) {
        if (!Double.isFinite(distanceMeters) || distanceMeters < 0 || distanceMeters > Long.MAX_VALUE) {
            throw new IllegalArgumentException("Candidate pickup distance is invalid");
        }

        return Math.round(distanceMeters);
    }

    private void exhaustAndPublish(OrderMatching matching, AssignmentOrderStateSnapshot order, Instant exhaustedAt) {
        matching.exhaust(exhaustedAt);

        log.info("Order matching exhausted matchingId={} orderId={}", matching.getId(), matching.getOrderId());

        eventPublisher.publishEvent(new OrderMatchingExhaustedEvent(
                matching.getId(),
                matching.getOrderId(),
                order.orderCode(),
                order.customerId(),
                exhaustedAt
        ));
    }
}
