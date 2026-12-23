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
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderMatchingTransactionalService {

    private final OrderAssignmentService orderService;
    private final ShipperAssignmentEligibilityService
            shipperEligibilityService;

    private final OrderMatchingRepository matchingRepository;
    private final DeliveryOfferRepository offerRepository;
    private final DeliveryAssignmentRepository assignmentRepository;
    private final AssignmentMatchingProperties properties;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public Optional<MatchingAttemptContext> prepare(
            Long matchingId,
            Long orderId,
            Instant now
    ) {
        requireMatchingInput(matchingId, orderId, now);

        AssignmentOrderStateSnapshot order =
                orderService.lockForAssignmentProcessing(orderId);

        OrderMatching matching = loadMatching(matchingId);
        requireMatchingRouting(matching, order.orderId());

        if (matching.getStatus()
                != OrderMatchingStatus.OFFERING) {
            return Optional.empty();
        }

        Optional<DeliveryOffer> pendingOffer =
                offerRepository.findByMatchingIdAndStatus(
                        matchingId,
                        DeliveryOfferStatus.PENDING
                );

        if (order.status() != OrderStatus.CREATED) {
            handleNonCreatedOrder(
                    order,
                    matching,
                    pendingOffer,
                    now
            );

            return Optional.empty();
        }

        if (!matching.isDueAt(now)) {
            return Optional.empty();
        }

        if (pendingOffer.isPresent()) {
            DeliveryOffer offer = pendingOffer.get();

            if (!offer.isExpiredAt(now)) {
                matching.scheduleNext(offer.getExpiresAt());

                return Optional.empty();
            }

            boolean rejected = offer.reject(now);

            if (!rejected) {
                throw new IllegalStateException(
                        "Expired pending Offer was not rejected"
                );
            }

            if (!matching.isDeadlineReachedAt(now)) {
                matching.scheduleNext(now);
            }
        }

        if (matching.isDeadlineReachedAt(now)) {
            exhaustAndPublish(matching, order, now);

            return Optional.empty();
        }

        return Optional.of(
                new MatchingAttemptContext(
                        matching.getId(),
                        matching.getOrderId(),
                        order.orderCode(),
                        order.pickupLatitude(),
                        order.pickupLongitude(),
                        matching.getSearchStartedAt(),
                        matching.getSearchDeadlineAt()
                )
        );
    }

    @Transactional
    public MatchingResult tryCreateOffer(
            MatchingAttemptContext attempt,
            NearbyShipperLocation candidate,
            Instant now
    ) {
        requireOfferInput(attempt, candidate, now);

        AssignmentOrderStateSnapshot order =
                orderService.lockForAssignmentProcessing(
                        attempt.orderId()
                );

        ShipperAssignmentEligibilitySnapshot shipper =
                shipperEligibilityService.lockForAssignment(
                        candidate.shipperId()
                );

        OrderMatching matching = loadMatching(attempt.matchingId());

        if (!sameSearchWindow(matching, attempt)) {
            return MatchingResult.SKIPPED;
        }

        if (order.status() != OrderStatus.CREATED
                || matching.getStatus()
                != OrderMatchingStatus.OFFERING) {
            return MatchingResult.SKIPPED;
        }

        if (!matching.isDueAt(now)) {
            return MatchingResult.WAITING;
        }

        if (matching.isDeadlineReachedAt(now)) {
            exhaustAndPublish(matching, order, now);
            return MatchingResult.EXHAUSTED;
        }

        if (offerRepository.existsByOrderIdAndStatus(
                order.orderId(),
                DeliveryOfferStatus.PENDING
        )) {
            return MatchingResult.WAITING;
        }

        if (!shipper.eligibleForNewAssignment()
                || isShipperBusy(candidate.shipperId())) {
            return MatchingResult.CANDIDATE_UNAVAILABLE;
        }

        Instant expiresAt = minimum(
                now.plus(BaseConstant.DELIVERY_OFFER_TTL)
                        .plus(BaseConstant.DELIVERY_OFFER_GRACE_PERIOD),
                matching.getSearchDeadlineAt()
        );

        DeliveryOffer offer = DeliveryOffer.create(
                matching.getId(),
                order.orderId(),
                candidate.shipperId(),
                toPickupDistanceMeters(candidate.distanceMeters()),
                candidate.locationUpdatedAt(),
                now,
                expiresAt
        );

        offer = offerRepository.saveAndFlush(offer);

        matching.scheduleNext(expiresAt);

        eventPublisher.publishEvent(
                new DeliveryOfferCreatedEvent(
                        offer.getId(),
                        offer.getOrderId(),
                        order.orderCode(),
                        offer.getShipperId(),
                        offer.getDisplayExpiresAt(),
                        now
                )
        );

        return MatchingResult.OFFER_CREATED;
    }

    @Transactional
    public MatchingResult scheduleRetry(
            Long matchingId,
            Long orderId,
            Instant now
    ) {
        requireMatchingInput(matchingId, orderId, now);

        AssignmentOrderStateSnapshot order =
                orderService.lockForAssignmentProcessing(orderId);

        OrderMatching matching = loadMatching(matchingId);
        requireMatchingRouting(matching, order.orderId());

        if (order.status() != OrderStatus.CREATED
                || matching.getStatus()
                != OrderMatchingStatus.OFFERING) {
            return MatchingResult.SKIPPED;
        }

        if (offerRepository.existsByMatchingIdAndStatus(
                matchingId,
                DeliveryOfferStatus.PENDING
        )) {
            return MatchingResult.WAITING;
        }

        if (matching.isDeadlineReachedAt(now)) {
            exhaustAndPublish(matching, order, now);
            return MatchingResult.EXHAUSTED;
        }

        Instant nextAttemptAt = minimum(
                now.plus(properties.getRetryDelay()),
                matching.getSearchDeadlineAt()
        );

        matching.scheduleNext(nextAttemptAt);
        return MatchingResult.RETRY_SCHEDULED;
    }

    private boolean isShipperBusy(Long shipperId) {
        return assignmentRepository.existsByShipperIdAndStatus(
                shipperId,
                DeliveryAssignmentStatus.ACTIVE
        ) || offerRepository.existsByShipperIdAndStatus(
                shipperId,
                DeliveryOfferStatus.PENDING
        );
    }

    private void handleNonCreatedOrder(
            AssignmentOrderStateSnapshot order,
            OrderMatching matching,
            Optional<DeliveryOffer> pendingOffer,
            Instant now
    ) {
        if (order.status() != OrderStatus.CANCELLED) {
            throw new IllegalStateException(
                    "OFFERING Matching belongs to Order status "
                            + order.status()
            );
        }

        pendingOffer.ifPresent(offer -> offer.cancel(now));

        if (matching.getStatus()
                == OrderMatchingStatus.OFFERING) {
            matching.cancel(now);
        }
    }

    private boolean sameSearchWindow(
            OrderMatching matching,
            MatchingAttemptContext attempt
    ) {
        return Objects.equals(
                matching.getSearchStartedAt(),
                attempt.searchStartedAt()
        ) && Objects.equals(
                matching.getSearchDeadlineAt(),
                attempt.searchDeadlineAt()
        );
    }

    private OrderMatching loadMatching(Long matchingId) {
        return matchingRepository
                .findById(matchingId)
                .orElseThrow(() -> new IllegalStateException(
                        "OrderMatching disappeared during processing"
                ));
    }

    private void requireMatchingRouting(
            OrderMatching matching,
            Long orderId
    ) {
        if (!Objects.equals(matching.getOrderId(), orderId)) {
            throw new IllegalStateException(
                    "OrderMatching belongs to a different Order"
            );
        }
    }

    private Instant minimum(Instant first, Instant second) {
        return first.isBefore(second) ? first : second;
    }

    private long toPickupDistanceMeters(double distanceMeters) {
        if (!Double.isFinite(distanceMeters)
                || distanceMeters < 0
                || distanceMeters > Long.MAX_VALUE) {
            throw new IllegalArgumentException(
                    "Candidate pickup distance is invalid"
            );
        }

        return Math.round(distanceMeters);
    }

    private void requireMatchingInput(
            Long matchingId,
            Long orderId,
            Instant now
    ) {
        if (matchingId == null
                || matchingId <= 0
                || orderId == null
                || orderId <= 0
                || now == null) {
            throw new IllegalArgumentException(
                    "Matching processing input is invalid"
            );
        }
    }

    private void requireOfferInput(
            MatchingAttemptContext attempt,
            NearbyShipperLocation candidate,
            Instant now
    ) {
        if (attempt == null
                || candidate == null
                || candidate.shipperId() == null
                || candidate.shipperId() <= 0
                || candidate.locationUpdatedAt() == null
                || now == null) {
            throw new IllegalArgumentException(
                    "Offer creation input is invalid"
            );
        }
    }

    @Transactional(readOnly = true)
    public MatchingResult resolveOfferInsertConflict(
            Long orderId,
            Long shipperId
    ) {
        if (offerRepository.existsByOrderIdAndStatus(
                orderId,
                DeliveryOfferStatus.PENDING
        )) {
            return MatchingResult.WAITING;
        }

        if (offerRepository.existsByShipperIdAndStatus(
                shipperId,
                DeliveryOfferStatus.PENDING
        )) {
            return MatchingResult.CANDIDATE_UNAVAILABLE;
        }

        return MatchingResult.SKIPPED;
    }

    private void exhaustAndPublish(
            OrderMatching matching,
            AssignmentOrderStateSnapshot order,
            Instant exhaustedAt
    ) {
        boolean exhausted = matching.exhaust(exhaustedAt);

        if (!exhausted) {
            throw new IllegalStateException(
                    "Due Matching was not exhausted"
            );
        }

        log.info(
                "Order matching exhausted matchingId={} orderId={}",
                matching.getId(),
                matching.getOrderId()
        );

        eventPublisher.publishEvent(
                new OrderMatchingExhaustedEvent(
                        matching.getId(),
                        matching.getOrderId(),
                        order.orderCode(),
                        order.customerId(),
                        exhaustedAt
                )
        );
    }

}