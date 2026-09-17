package com.project.order_and_delivery_management.assignment.internal.service;

import com.project.order_and_delivery_management.assignment.api.event.DeliveryOfferCreatedEvent;
import com.project.order_and_delivery_management.assignment.api.event.OrderMatchingExhaustedEvent;
import com.project.order_and_delivery_management.assignment.internal.config.AssignmentMatchingProperties;
import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryOffer;
import com.project.order_and_delivery_management.assignment.internal.entity.OrderMatching;
import com.project.order_and_delivery_management.assignment.internal.model.MatchingAttemptContext;
import com.project.order_and_delivery_management.assignment.internal.model.MatchingPreparation;
import com.project.order_and_delivery_management.assignment.internal.model.MatchingResult;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryOfferRepository;
import com.project.order_and_delivery_management.assignment.internal.repository.OrderMatchingRepository;
import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentStatus;
import com.project.order_and_delivery_management.core.constant.DeliveryOfferStatus;
import com.project.order_and_delivery_management.core.constant.OrderMatchingStatus;
import com.project.order_and_delivery_management.core.constant.OrderStatus;
import com.project.order_and_delivery_management.location.api.model.NearbyShipperLocation;
import com.project.order_and_delivery_management.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.order_and_delivery_management.order.api.service.OrderAssignmentService;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperAssignmentEligibilitySnapshot;
import com.project.order_and_delivery_management.user.api.service.ShipperAssignmentEligibilityService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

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
    public MatchingPreparation prepare(
            Long matchingId,
            Instant now
    ) {
        requireMatchingInput(matchingId, now);

        OrderMatching routing = matchingRepository
                .findById(matchingId)
                .orElse(null);

        if (routing == null) {
            return MatchingPreparation.completed(
                    MatchingResult.SKIPPED
            );
        }

        AssignmentOrderStateSnapshot order =
                orderService.lockForAssignmentProcessing(
                        routing.getOrderId()
                );

        OrderMatching matching = lockMatching(matchingId);
        requireMatchingRouting(matching, order.orderId());

        if (matching.getStatus()
                != OrderMatchingStatus.OFFERING) {
            return MatchingPreparation.completed(
                    MatchingResult.SKIPPED
            );
        }

        Optional<DeliveryOffer> pendingOffer =
                offerRepository.findByMatchingIdAndStatusForUpdate(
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

            return MatchingPreparation.completed(
                    MatchingResult.SKIPPED
            );
        }

        if (!matching.isDueAt(now)) {
            return MatchingPreparation.completed(
                    MatchingResult.WAITING
            );
        }

        if (pendingOffer.isPresent()) {
            DeliveryOffer offer = pendingOffer.get();

            if (!offer.isExpiredAt(now)) {
                matching.scheduleNext(offer.getExpiresAt());

                return MatchingPreparation.completed(
                        MatchingResult.WAITING
                );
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

            return MatchingPreparation.completed(
                    MatchingResult.EXHAUSTED
            );
        }

        return MatchingPreparation.ready(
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

        /*
         * Lock order bắt buộc:
         * Order -> Shipper -> Matching.
         */
        ShipperAssignmentEligibilitySnapshot shipper =
                shipperEligibilityService.lockForAssignment(
                        candidate.shipperId()
                );

        OrderMatching matching =
                lockMatching(attempt.matchingId());

        requireMatchingRouting(matching, order.orderId());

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

        if (offerRepository.existsByMatchingIdAndStatus(
                matching.getId(),
                DeliveryOfferStatus.PENDING
        ) || offerRepository.existsByOrderIdAndStatus(
                order.orderId(),
                DeliveryOfferStatus.PENDING
        )) {
            return MatchingResult.WAITING;
        }

        requireOrderHasNoActiveAssignment(order.orderId());

        if (!shipper.eligibleForNewAssignment()
                || candidateHasConflict(
                matching,
                candidate.shipperId()
        )) {
            return MatchingResult.CANDIDATE_UNAVAILABLE;
        }

        Instant expiresAt = minimum(
                now.plus(BaseConstant.DELIVERY_OFFER_TTL),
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

        /*
         * Flush tại đây để generated unique indexes bắt race
         * ngay trong transaction này.
         */
        offer = offerRepository.saveAndFlush(offer);

        matching.scheduleNext(expiresAt);

        eventPublisher.publishEvent(
                new DeliveryOfferCreatedEvent(
                        offer.getId(),
                        offer.getOrderId(),
                        order.orderCode(),
                        offer.getShipperId(),
                        offer.getExpiresAt(),
                        now
                )
        );

        return MatchingResult.OFFER_CREATED;
    }

    @Transactional
    public MatchingResult scheduleRetry(
            Long matchingId,
            Instant now
    ) {
        requireMatchingInput(matchingId, now);

        OrderMatching routing = matchingRepository
                .findById(matchingId)
                .orElse(null);

        if (routing == null) {
            return MatchingResult.SKIPPED;
        }

        AssignmentOrderStateSnapshot order =
                orderService.lockForAssignmentProcessing(
                        routing.getOrderId()
                );

        OrderMatching matching = lockMatching(matchingId);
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

    private boolean candidateHasConflict(
            OrderMatching matching,
            Long shipperId
    ) {
        if (assignmentRepository.existsByShipperIdAndStatus(
                shipperId,
                DeliveryAssignmentStatus.ACTIVE
        )) {
            return true;
        }

        if (offerRepository.existsByShipperIdAndStatus(
                shipperId,
                DeliveryOfferStatus.PENDING
        )) {
            return true;
        }

        if (offerRepository
                .existsByMatchingIdAndShipperIdAndOfferedAtGreaterThanEqual(
                        matching.getId(),
                        shipperId,
                        matching.getSearchStartedAt()
                )) {
            return true;
        }

        return assignmentRepository
                .existsByOrderIdAndShipperIdAndStatusAndEndedAtGreaterThanEqual(
                        matching.getOrderId(),
                        shipperId,
                        DeliveryAssignmentStatus.CANCELLED,
                        matching.getSearchStartedAt()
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

    private void requireOrderHasNoActiveAssignment(Long orderId) {
        if (assignmentRepository.existsByOrderIdAndStatus(
                orderId,
                DeliveryAssignmentStatus.ACTIVE
        )) {
            throw new IllegalStateException(
                    "CREATED Order already has an active Assignment"
            );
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

    private OrderMatching lockMatching(Long matchingId) {
        return matchingRepository
                .findByIdForUpdate(matchingId)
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
            Instant now
    ) {
        if (matchingId == null
                || matchingId <= 0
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
            Long matchingId,
            Long orderId,
            Long shipperId
    ) {
        if (offerRepository.existsByMatchingIdAndStatus(
                matchingId,
                DeliveryOfferStatus.PENDING
        ) || offerRepository.existsByOrderIdAndStatus(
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

        eventPublisher.publishEvent(
                new OrderMatchingExhaustedEvent(
                        matching.getId(),
                        matching.getOrderId(),
                        order.orderCode(),
                        order.customerId(),
                        order.receiverCustomerId(),
                        exhaustedAt
                )
        );
    }

}