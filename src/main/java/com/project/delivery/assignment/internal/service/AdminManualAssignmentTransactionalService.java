package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.api.event.DeliveryAssignmentCancelledEvent;
import com.project.delivery.assignment.api.event.DeliveryAssignmentCreatedEvent;
import com.project.delivery.assignment.api.event.DeliveryOfferCancelledEvent;
import com.project.delivery.assignment.internal.entity.DeliveryAssignment;
import com.project.delivery.assignment.internal.entity.DeliveryOffer;
import com.project.delivery.assignment.internal.entity.OrderMatching;
import com.project.delivery.assignment.internal.model.AdminManualAssignmentResult;
import com.project.delivery.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.delivery.assignment.internal.repository.DeliveryOfferRepository;
import com.project.delivery.assignment.internal.repository.OrderMatchingRepository;
import com.project.delivery.commission.api.dto.request.HoldAssignmentCommissionCommand;
import com.project.delivery.commission.api.dto.request.SettleAssignmentCommissionCommand;
import com.project.delivery.commission.api.service.AssignmentCommissionService;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.core.constant.DeliveryOfferStatus;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.delivery.order.api.service.OrderAssignmentService;
import com.project.delivery.shipper.api.dto.response.ShipperAssignmentEligibilitySnapshot;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.api.service.ShipperAssignmentEligibilityService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class AdminManualAssignmentTransactionalService {

    private final OrderAssignmentService orderService;
    private final ShipperAssignmentEligibilityService
            shipperEligibilityService;

    private final OrderMatchingRepository matchingRepository;
    private final DeliveryOfferRepository offerRepository;
    private final DeliveryAssignmentRepository assignmentRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final AssignmentCommissionService commissionService;
    private final OrderMatchingInitializationService matchingInitializationService;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminManualAssignmentResult assign(
            Long orderId,
            Long targetShipperId,
            String reason
    ) {
        validateInput(orderId, targetShipperId);

        AssignmentOrderStateSnapshot order = orderService.lockForAssignmentProcessing(orderId);

        if (order.status() != OrderStatus.CREATED && order.status() != OrderStatus.ASSIGNED) {
            throw new BusinessException(HttpStatus.CONFLICT, ErrorCode.MANUAL_ASSIGNMENT_NOT_ALLOWED);
        }

        DeliveryAssignment previous = assignmentRepository
                .findByOrderIdAndStatus(orderId, DeliveryAssignmentStatus.ACTIVE)
                .orElse(null);

        ShipperAssignmentEligibilitySnapshot target = lockShippersInOrder(
                previous == null ? null : previous.getShipperId(),
                targetShipperId
        );

        OrderMatching matching = matchingRepository.findByOrderId(orderId)
                .orElseGet(() -> matchingInitializationService.startForLockedOrder(order));

        AssignmentStateGuard.requireConsistent(order, matching, previous);

        if (previous != null && previous.getShipperId().equals(targetShipperId)) {
            return new AdminManualAssignmentResult(previous, false);
        }

        if (target.accessStatus() != ShipperAccessStatus.ACTIVE
                || target.onboardingStatus() != ShipperOnboardingStatus.APPROVED) {
            throw new BusinessException(HttpStatus.CONFLICT, ErrorCode.MANUAL_ASSIGNMENT_SHIPPER_UNAVAILABLE);
        }

        Instant assignedAt = Instant.now();

        offerRepository.findByOrderIdAndStatus(orderId, DeliveryOfferStatus.PENDING)
                .ifPresent(offer -> cancelOffer(offer, assignedAt));

        requireNotBusy(targetShipperId);

        if (previous != null) {
            requireReassignmentReason(reason);
            previous.cancelByAdmin(assignedAt, reason);
            orderService.releaseForReassignment(orderId);
            assignmentRepository.flush();
        }

        orderService.assign(orderId, assignedAt);
        matching.assignManually(assignedAt);

        DeliveryAssignment assignment = assignmentRepository.saveAndFlush(
                DeliveryAssignment.createManually(orderId, targetShipperId, assignedAt)
        );

        applyCommission(order, previous, assignment, assignedAt);
        publishEvents(order, previous, assignment, assignedAt);

        return new AdminManualAssignmentResult(assignment, true);
    }

    private void cancelOffer(DeliveryOffer offer, Instant cancelledAt) {
        offer.cancel(cancelledAt);

        eventPublisher.publishEvent(new DeliveryOfferCancelledEvent(
                offer.getId(),
                offer.getOrderId(),
                offer.getShipperId(),
                cancelledAt
        ));
    }

    private void requireNotBusy(Long shipperId) {
        if (offerRepository.existsByShipperIdAndStatus(shipperId, DeliveryOfferStatus.PENDING)
                || assignmentRepository.existsByShipperIdAndStatus(shipperId, DeliveryAssignmentStatus.ACTIVE)) {
            throw new BusinessException(HttpStatus.CONFLICT, ErrorCode.MANUAL_ASSIGNMENT_SHIPPER_UNAVAILABLE);
        }
    }

    private ShipperAssignmentEligibilitySnapshot
    lockShippersInOrder(
            Long previousShipperId,
            Long targetShipperId
    ) {
        List<Long> shipperIds = Stream
                .of(previousShipperId, targetShipperId)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .toList();

        ShipperAssignmentEligibilitySnapshot target = null;

        for (Long shipperId : shipperIds) {
            ShipperAssignmentEligibilitySnapshot snapshot =
                    shipperEligibilityService
                            .lockForAssignment(shipperId);

            if (shipperId.equals(targetShipperId)) {
                target = snapshot;
            }
        }

        if (target == null) {
            throw new IllegalStateException(
                    "Target Shipper was not locked"
            );
        }

        return target;
    }

    private void requireReassignmentReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }

    private void publishEvents(
            AssignmentOrderStateSnapshot order,
            DeliveryAssignment previous,
            DeliveryAssignment assignment,
            Instant occurredAt
    ) {
        if (previous != null) {
            eventPublisher.publishEvent(
                    new DeliveryAssignmentCancelledEvent(
                            previous.getId(),
                            previous.getOrderId(),
                            order.orderCode(),
                            previous.getShipperId(),
                            order.customerId(),
                            previous.getCancelledBy(),
                            occurredAt
                    )
            );
        }

        eventPublisher.publishEvent(
                new DeliveryAssignmentCreatedEvent(
                        assignment.getId(),
                        assignment.getOfferId(),
                        assignment.getOrderId(),
                        order.orderCode(),
                        assignment.getShipperId(),
                        occurredAt
                )
        );
    }

    private void applyCommission(
            AssignmentOrderStateSnapshot order,
            DeliveryAssignment previous,
            DeliveryAssignment current,
            Instant assignedAt
    ) {
        HoldAssignmentCommissionCommand holdCommand =
                new HoldAssignmentCommissionCommand(
                        current.getId(),
                        current.getOrderId(),
                        current.getShipperId(),
                        order.grossShippingFee(),
                        order.currency(),
                        assignedAt
                );

        if (previous == null) {
            commissionService.hold(holdCommand);
            return;
        }

        commissionService.replace(
                new SettleAssignmentCommissionCommand(
                        previous.getId(),
                        previous.getOrderId(),
                        previous.getShipperId(),
                        assignedAt
                ),
                holdCommand
        );
    }

    private void validateInput(
            Long orderId,
            Long shipperId
    ) {
        if (orderId == null || orderId <= 0
                || shipperId == null || shipperId <= 0) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }
}
