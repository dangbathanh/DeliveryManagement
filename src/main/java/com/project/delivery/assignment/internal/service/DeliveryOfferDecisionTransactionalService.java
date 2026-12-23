package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.api.event.DeliveryAssignmentCreatedEvent;
import com.project.delivery.assignment.internal.entity.DeliveryAssignment;
import com.project.delivery.assignment.internal.entity.DeliveryOffer;
import com.project.delivery.assignment.internal.entity.OrderMatching;
import com.project.delivery.assignment.internal.event.DeliveryOfferRejectedEvent;
import com.project.delivery.assignment.internal.model.DeliveryOfferDecisionResult;
import com.project.delivery.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.delivery.assignment.internal.repository.DeliveryOfferRepository;
import com.project.delivery.assignment.internal.repository.OrderMatchingRepository;
import com.project.delivery.commission.api.dto.request.HoldAssignmentCommissionCommand;
import com.project.delivery.commission.api.service.AssignmentCommissionService;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.core.constant.DeliveryOfferStatus;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.constant.OrderMatchingStatus;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.delivery.order.api.service.OrderAssignmentService;
import com.project.delivery.shipper.api.dto.response.ShipperAssignmentEligibilitySnapshot;
import com.project.delivery.shipper.api.service.ShipperAssignmentEligibilityService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class DeliveryOfferDecisionTransactionalService {

    private final OrderAssignmentService orderService;
    private final ShipperAssignmentEligibilityService shipperEligibilityService;
    private final OrderMatchingRepository matchingRepository;
    private final DeliveryOfferRepository offerRepository;
    private final DeliveryAssignmentRepository assignmentRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final AssignmentCommissionService commissionService;

    @Transactional
    public DeliveryOfferDecisionResult accept(Long offerId, Long orderId, Long shipperId) {
        AssignmentOrderStateSnapshot order = orderService.lockForAssignmentProcessing(orderId);
        ShipperAssignmentEligibilitySnapshot shipper = shipperEligibilityService.lockForAssignment(shipperId);
        OrderMatching matching = loadMatching(orderId);
        DeliveryOffer offer = loadOwnedOffer(offerId, shipperId, matching);

        if (offer.getStatus() == DeliveryOfferStatus.ACCEPTED) {
            return DeliveryOfferDecisionResult.alreadyAccepted(loadAssignmentId(offerId));
        }

        requirePending(order, matching, offer);

        Instant decidedAt = Instant.now();

        if (offer.isExpiredAt(decidedAt)) {
            rejectAndContinueMatching(offer, matching, decidedAt);
            return DeliveryOfferDecisionResult.expired();
        }

        requireAvailable(shipper);

        orderService.assign(orderId, decidedAt);
        matching.assign(decidedAt);
        offer.accept(decidedAt);

        DeliveryAssignment assignment = assignmentRepository.saveAndFlush(
                DeliveryAssignment.create(orderId, shipperId, offerId, decidedAt)
        );

        commissionService.hold(new HoldAssignmentCommissionCommand(
                assignment.getId(),
                orderId,
                shipperId,
                order.grossShippingFee(),
                order.currency(),
                decidedAt
        ));

        eventPublisher.publishEvent(new DeliveryAssignmentCreatedEvent(
                assignment.getId(),
                offerId,
                orderId,
                order.orderCode(),
                shipperId,
                decidedAt
        ));

        return DeliveryOfferDecisionResult.accepted(assignment.getId());
    }

    @Transactional
    public DeliveryOfferDecisionResult reject(Long offerId, Long orderId, Long shipperId) {
        AssignmentOrderStateSnapshot order = orderService.lockForAssignmentProcessing(orderId);
        OrderMatching matching = loadMatching(orderId);
        DeliveryOffer offer = loadOwnedOffer(offerId, shipperId, matching);

        if (offer.getStatus() == DeliveryOfferStatus.REJECTED) {
            return DeliveryOfferDecisionResult.rejected();
        }

        requirePending(order, matching, offer);
        rejectAndContinueMatching(offer, matching, Instant.now());

        return DeliveryOfferDecisionResult.rejected();
    }

    private void rejectAndContinueMatching(DeliveryOffer offer, OrderMatching matching, Instant decidedAt) {
        offer.reject(decidedAt);
        matching.scheduleNext(decidedAt);
        eventPublisher.publishEvent(new DeliveryOfferRejectedEvent(matching.getOrderId()));
    }

    private OrderMatching loadMatching(Long orderId) {
        return matchingRepository.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalStateException("Order " + orderId + " has no Matching"));
    }

    private DeliveryOffer loadOwnedOffer(Long offerId, Long shipperId, OrderMatching matching) {
        DeliveryOffer offer = offerRepository.findByIdAndShipperId(offerId, shipperId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.DELIVERY_OFFER_NOT_FOUND
                ));

        if (!offer.getMatchingId().equals(matching.getId())) {
            throw new IllegalStateException("Offer " + offerId + " belongs to another Matching");
        }

        return offer;
    }

    private Long loadAssignmentId(Long offerId) {
        return assignmentRepository.findByOfferId(offerId)
                .map(DeliveryAssignment::getId)
                .orElseThrow(() -> new IllegalStateException("Accepted Offer " + offerId + " has no Assignment"));
    }

    private void requirePending(AssignmentOrderStateSnapshot order, OrderMatching matching, DeliveryOffer offer) {
        if (!offer.isPending()) {
            throw new BusinessException(HttpStatus.CONFLICT, ErrorCode.DELIVERY_OFFER_NOT_PENDING);
        }

        if (order.status() != OrderStatus.CREATED || matching.getStatus() != OrderMatchingStatus.OFFERING) {
            throw new IllegalStateException(
                    "Pending Offer has Order " + order.status() + " and Matching " + matching.getStatus()
            );
        }
    }

    private void requireAvailable(ShipperAssignmentEligibilitySnapshot shipper) {
        if (!shipper.eligibleForNewAssignment()) {
            throw new BusinessException(HttpStatus.CONFLICT, ErrorCode.DELIVERY_OFFER_ACCEPT_NOT_ALLOWED);
        }

        if (assignmentRepository.existsByShipperIdAndStatus(
                shipper.shipperId(),
                DeliveryAssignmentStatus.ACTIVE
        )) {
            throw new BusinessException(HttpStatus.CONFLICT, ErrorCode.SHIPPER_ACTIVE_ASSIGNMENT_EXISTS);
        }
    }
}
