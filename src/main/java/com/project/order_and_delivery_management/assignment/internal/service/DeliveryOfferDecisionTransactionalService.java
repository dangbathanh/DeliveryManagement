package com.project.order_and_delivery_management.assignment.internal.service;

import com.project.order_and_delivery_management.assignment.api.event.DeliveryAssignmentCreatedEvent;
import com.project.order_and_delivery_management.assignment.api.event.OrderMatchingExhaustedEvent;
import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryAssignment;
import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryOffer;
import com.project.order_and_delivery_management.assignment.internal.entity.OrderMatching;
import com.project.order_and_delivery_management.assignment.internal.model.DeliveryOfferDecisionResult;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryOfferRepository;
import com.project.order_and_delivery_management.assignment.internal.repository.OrderMatchingRepository;
import com.project.order_and_delivery_management.commission.api.dto.request.HoldAssignmentCommissionCommand;
import com.project.order_and_delivery_management.commission.api.service.AssignmentCommissionService;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentStatus;
import com.project.order_and_delivery_management.core.constant.DeliveryOfferStatus;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.OrderMatchingStatus;
import com.project.order_and_delivery_management.core.constant.OrderStatus;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.order_and_delivery_management.order.api.service.OrderAssignmentService;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperAssignmentEligibilitySnapshot;
import com.project.order_and_delivery_management.user.api.service.ShipperAssignmentEligibilityService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class DeliveryOfferDecisionTransactionalService {

    private final OrderAssignmentService orderService;
    private final ShipperAssignmentEligibilityService
            shipperEligibilityService;

    private final OrderMatchingRepository matchingRepository;
    private final DeliveryOfferRepository offerRepository;
    private final DeliveryAssignmentRepository assignmentRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final AssignmentCommissionService commissionService;

    @Transactional
    public DeliveryOfferDecisionResult accept(
            Long offerId,
            Long orderId,
            Long matchingId,
            Long shipperId
    ) {
        requireInput(offerId, orderId, matchingId, shipperId);

        /*
         * Lock order:
         * Order -> Shipper -> Matching -> Offer -> Assignment.
         */
        AssignmentOrderStateSnapshot order =
                orderService.lockForAssignmentProcessing(orderId);

        ShipperAssignmentEligibilitySnapshot shipper =
                shipperEligibilityService.lockForAssignment(
                        shipperId
                );

        OrderMatching matching = lockMatching(matchingId);

        DeliveryOffer offer =
                lockOwnedOffer(offerId, shipperId);

        requireRouting(
                offerId,
                orderId,
                matchingId,
                shipperId,
                matching,
                offer
        );

        Optional<DeliveryAssignment> existingAssignment =
                assignmentRepository.findByOfferIdForUpdate(
                        offerId
                );

        if (offer.getStatus()
                == DeliveryOfferStatus.ACCEPTED) {
            DeliveryAssignment assignment =
                    existingAssignment.orElseThrow(() ->
                            new IllegalStateException(
                                    "Accepted Offer has no Assignment"
                            )
                    );

            requireExistingAssignment(
                    assignment,
                    offerId,
                    orderId,
                    shipperId
            );

            return DeliveryOfferDecisionResult
                    .alreadyAccepted(assignment.getId());
        }

        if (existingAssignment.isPresent()) {
            throw new IllegalStateException(
                    "Non-accepted Offer already has an Assignment"
            );
        }

        requirePending(offer);
        requirePendingState(order, matching);

        Instant decidedAt = Instant.now();

        if (offer.isExpiredAt(decidedAt)) {
            rejectAndContinueMatching(
                    order,
                    offer,
                    matching,
                    decidedAt
            );

            return DeliveryOfferDecisionResult.expired();
        }

        if (!shipper.eligibleForNewAssignment()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.DELIVERY_OFFER_ACCEPT_NOT_ALLOWED
            );
        }

        requireNoActiveAssignment(orderId, shipperId);

        orderService.assign(orderId, decidedAt);

        boolean matchingAssigned =
                matching.assign(decidedAt);

        boolean offerAccepted =
                offer.accept(decidedAt);

        if (!matchingAssigned || !offerAccepted) {
            throw new IllegalStateException(
                    "Eligible Offer could not be accepted"
            );
        }

        DeliveryAssignment assignment =
                DeliveryAssignment.create(
                        orderId,
                        shipperId,
                        offerId,
                        decidedAt
                );

        assignment =
                assignmentRepository.saveAndFlush(assignment);

        commissionService.hold(
                new HoldAssignmentCommissionCommand(
                        assignment.getId(),
                        assignment.getOrderId(),
                        assignment.getShipperId(),
                        order.grossShippingFee(),
                        order.currency(),
                        assignment.getAssignedAt()
                )
        );

        eventPublisher.publishEvent(
                new DeliveryAssignmentCreatedEvent(
                        assignment.getId(),
                        assignment.getOfferId(),
                        assignment.getOrderId(),
                        order.orderCode(),
                        assignment.getShipperId(),
                        assignment.getAssignedAt()
                )
        );

        return DeliveryOfferDecisionResult.accepted(
                assignment.getId()
        );
    }

    @Transactional
    public DeliveryOfferDecisionResult reject(
            Long offerId,
            Long orderId,
            Long matchingId,
            Long shipperId
    ) {
        requireInput(offerId, orderId, matchingId, shipperId);

        /*
         * Reject không thay đổi Shipper:
         * Order -> Matching -> Offer.
         */
        AssignmentOrderStateSnapshot order =
                orderService.lockForAssignmentProcessing(orderId);

        OrderMatching matching = lockMatching(matchingId);

        DeliveryOffer offer =
                lockOwnedOffer(offerId, shipperId);

        requireRouting(
                offerId,
                orderId,
                matchingId,
                shipperId,
                matching,
                offer
        );

        if (offer.getStatus() == DeliveryOfferStatus.REJECTED) {
            return DeliveryOfferDecisionResult.rejected();
        }

        requirePending(offer);
        requirePendingState(order, matching);

        Instant decidedAt = Instant.now();

        rejectAndContinueMatching(
                order,
                offer,
                matching,
                decidedAt
        );

        return DeliveryOfferDecisionResult.rejected();
    }

    private void rejectAndContinueMatching(
            AssignmentOrderStateSnapshot order,
            DeliveryOffer offer,
            OrderMatching matching,
            Instant decidedAt
    ) {
        boolean rejected = offer.reject(decidedAt);

        if (!rejected) {
            throw new IllegalStateException(
                    "Pending Offer was not rejected"
            );
        }

        if (matching.isDeadlineReachedAt(decidedAt)) {
            boolean exhausted = matching.exhaust(decidedAt);

            if (!exhausted) {
                throw new IllegalStateException(
                        "Matching was not exhausted at deadline"
                );
            }

            eventPublisher.publishEvent(
                    new OrderMatchingExhaustedEvent(
                            matching.getId(),
                            matching.getOrderId(),
                            order.orderCode(),
                            order.customerId(),
                            order.receiverCustomerId(),
                            decidedAt
                    )
            );

            return;
        }

        /*
         * Manual reject và timeout đều làm Matching đến hạn ngay.
         */
        matching.scheduleNext(decidedAt);
    }

    private OrderMatching lockMatching(Long matchingId) {
        return matchingRepository
                .findByIdForUpdate(matchingId)
                .orElseThrow(() -> new IllegalStateException(
                        "Offer OrderMatching does not exist"
                ));
    }

    private DeliveryOffer lockOwnedOffer(
            Long offerId,
            Long shipperId
    ) {
        return offerRepository
                .findByIdAndShipperIdForUpdate(
                        offerId,
                        shipperId
                )
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.DELIVERY_OFFER_NOT_FOUND
                ));
    }

    private void requirePending(DeliveryOffer offer) {
        if (!offer.isPending()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.DELIVERY_OFFER_NOT_PENDING
            );
        }
    }

    private void requirePendingState(
            AssignmentOrderStateSnapshot order,
            OrderMatching matching
    ) {
        if (order.status() != OrderStatus.CREATED) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.DELIVERY_OFFER_ACCEPT_NOT_ALLOWED
            );
        }

        if (matching.getStatus()
                != OrderMatchingStatus.OFFERING) {
            throw new IllegalStateException(
                    "Pending Offer belongs to non-OFFERING Matching"
            );
        }
    }

    private void requireNoActiveAssignment(
            Long orderId,
            Long shipperId
    ) {
        if (assignmentRepository.existsByOrderIdAndStatus(
                orderId,
                DeliveryAssignmentStatus.ACTIVE
        )) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.DELIVERY_OFFER_ACCEPT_NOT_ALLOWED
            );
        }

        if (assignmentRepository.existsByShipperIdAndStatus(
                shipperId,
                DeliveryAssignmentStatus.ACTIVE
        )) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.SHIPPER_ACTIVE_ASSIGNMENT_EXISTS
            );
        }
    }

    private void requireExistingAssignment(
            DeliveryAssignment assignment,
            Long offerId,
            Long orderId,
            Long shipperId
    ) {
        boolean valid =
                Objects.equals(
                        assignment.getOfferId(),
                        offerId
                )
                        && Objects.equals(
                        assignment.getOrderId(),
                        orderId
                )
                        && Objects.equals(
                        assignment.getShipperId(),
                        shipperId
                );

        if (!valid) {
            throw new IllegalStateException(
                    "Accepted Offer Assignment is inconsistent"
            );
        }
    }

    private void requireRouting(
            Long offerId,
            Long orderId,
            Long matchingId,
            Long shipperId,
            OrderMatching matching,
            DeliveryOffer offer
    ) {
        boolean valid =
                Objects.equals(offer.getId(), offerId)
                        && Objects.equals(
                        offer.getOrderId(),
                        orderId
                )
                        && Objects.equals(
                        offer.getMatchingId(),
                        matchingId
                )
                        && Objects.equals(
                        offer.getShipperId(),
                        shipperId
                )
                        && Objects.equals(
                        matching.getId(),
                        matchingId
                )
                        && Objects.equals(
                        matching.getOrderId(),
                        orderId
                );

        if (!valid) {
            throw new IllegalStateException(
                    "Offer routing does not match stored state"
            );
        }
    }

    private void requireInput(
            Long offerId,
            Long orderId,
            Long matchingId,
            Long shipperId
    ) {
        if (offerId == null || offerId <= 0
                || orderId == null || orderId <= 0
                || matchingId == null || matchingId <= 0
                || shipperId == null || shipperId <= 0) {
            throw new IllegalArgumentException(
                    "Offer decision input is invalid"
            );
        }
    }
}