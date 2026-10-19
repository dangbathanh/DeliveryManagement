package com.project.order_and_delivery_management.assignment.internal.service;

import com.project.order_and_delivery_management.assignment.api.event.DeliveryAssignmentCancelledEvent;
import com.project.order_and_delivery_management.assignment.api.event.DeliveryAssignmentCreatedEvent;
import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryAssignment;
import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryOffer;
import com.project.order_and_delivery_management.assignment.internal.entity.OrderMatching;
import com.project.order_and_delivery_management.assignment.internal.model.AdminManualAssignmentResult;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryOfferRepository;
import com.project.order_and_delivery_management.assignment.internal.repository.OrderMatchingRepository;
import com.project.order_and_delivery_management.commission.api.dto.request.HoldAssignmentCommissionCommand;
import com.project.order_and_delivery_management.commission.api.dto.request.SettleAssignmentCommissionCommand;
import com.project.order_and_delivery_management.commission.api.service.AssignmentCommissionService;
import com.project.order_and_delivery_management.core.constant.*;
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
import java.util.List;
import java.util.Objects;
import java.util.Optional;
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

    @Transactional
    public AdminManualAssignmentResult assign(
            Long orderId,
            Long targetShipperId,
            String reason
    ) {
        validateInput(orderId, targetShipperId);

        /*
         * Lock Order trước để chặn mọi command khác của cùng Order.
         */
        AssignmentOrderStateSnapshot order =
                orderService.lockForAssignmentProcessing(orderId);

        if (order.status() != OrderStatus.CREATED
                && order.status() != OrderStatus.ASSIGNED) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.MANUAL_ASSIGNMENT_NOT_ALLOWED
            );
        }

        DeliveryAssignment routing = null;

        if (order.status() == OrderStatus.ASSIGNED) {
            routing = assignmentRepository
                    .findByOrderIdAndStatus(
                            orderId,
                            DeliveryAssignmentStatus.ACTIVE
                    )
                    .orElseThrow(() ->
                            new IllegalStateException(
                                    "ASSIGNED Order has no active Assignment"
                            )
                    );

            if (routing.getPickedUpAt() != null) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        ErrorCode.MANUAL_ASSIGNMENT_NOT_ALLOWED
                );
            }
        } else if (assignmentRepository.existsByOrderIdAndStatus(
                orderId,
                DeliveryAssignmentStatus.ACTIVE
        )) {
            throw new IllegalStateException(
                    "CREATED Order has an active Assignment"
            );
        }

        Long previousShipperId =
                routing == null ? null : routing.getShipperId();

        /*
         * Lock các Shipper theo ID tăng dần để tránh deadlock
         * khi hai Admin đồng thời đổi chéo Shipper.
         */
        ShipperAssignmentEligibilitySnapshot target =
                lockShippersInOrder(
                        previousShipperId,
                        targetShipperId
                );

        OrderMatching matching = matchingRepository
                .findByOrderIdForUpdate(orderId)
                .orElseThrow(() -> new IllegalStateException(
                        "Manual Assignment Order has no Matching"
                ));

        DeliveryAssignment previous =
                routing == null
                        ? null
                        : assignmentRepository
                        .findByIdForUpdate(routing.getId())
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Active Assignment disappeared"
                                )
                        );

        requireConsistentState(
                order,
                matching,
                previous
        );

        /*
         * Idempotent theo desired state: đã đúng Shipper thì no-op.
         */
        if (previous != null
                && previous.getShipperId()
                .equals(targetShipperId)) {
            return new AdminManualAssignmentResult(
                    previous,
                    false
            );
        }

        /*
         * Manual dispatch không yêu cầu ONLINE,
         * nhưng Shipper vẫn phải ACTIVE.
         */
        if (target.accountStatus() != AccountStatus.ACTIVE) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.MANUAL_ASSIGNMENT_SHIPPER_UNAVAILABLE
            );
        }

        Instant assignedAt = Instant.now();

        Optional<DeliveryOffer> pendingOffer =
                offerRepository
                        .findByMatchingIdAndStatusForUpdate(
                                matching.getId(),
                                DeliveryOfferStatus.PENDING
                        );

        if (order.status() == OrderStatus.ASSIGNED
                && pendingOffer.isPresent()) {
            throw new IllegalStateException(
                    "ASSIGNED Matching still has a pending Offer"
            );
        }

        pendingOffer.ifPresent(offer -> {
            if (!offer.getOrderId().equals(orderId)) {
                throw new IllegalStateException(
                        "Pending Offer belongs to another Order"
                );
            }

            if (!offer.cancel(assignedAt)) {
                throw new IllegalStateException(
                        "Pending Offer could not be cancelled"
                );
            }
        });

        /*
         * Sau khi Offer của Order hiện tại đã bị cancel,
         * một pending Offer còn lại phải thuộc Order khác.
         * Target Shipper đang được lock nên không thể phát sinh
         * pending Offer mới trong lúc kiểm tra.
         */
        if (offerRepository.existsByShipperIdAndStatus(
                targetShipperId,
                DeliveryOfferStatus.PENDING
        )) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.MANUAL_ASSIGNMENT_SHIPPER_UNAVAILABLE
            );
        }

        if (assignmentRepository.existsByShipperIdAndStatus(
                targetShipperId,
                DeliveryAssignmentStatus.ACTIVE
        )) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.MANUAL_ASSIGNMENT_SHIPPER_UNAVAILABLE
            );
        }

        if (previous != null) {
            requireReassignmentReason(reason);

            if (!previous.cancelByAdmin(
                    assignedAt,
                    reason
            )) {
                throw new IllegalStateException(
                        "Previous Assignment was not cancelled"
                );
            }

            orderService.releaseForReassignment(orderId);

            /*
             * Giải phóng generated active_order_id và
             * active_shipper_id trước khi insert Assignment mới.
             */
            assignmentRepository.flush();
        }

        orderService.assign(orderId, assignedAt);

        if (!matching.assignManually(assignedAt)) {
            throw new IllegalStateException(
                    "Matching was not manually assigned"
            );
        }

        DeliveryAssignment assignment =
                DeliveryAssignment.createManually(
                        orderId,
                        targetShipperId,
                        assignedAt
                );

        assignment =
                assignmentRepository.saveAndFlush(assignment);

        applyCommission(
                order,
                previous,
                assignment,
                assignedAt
        );

        publishEvents(
                order,
                previous,
                assignment,
                assignedAt
        );

        return new AdminManualAssignmentResult(
                assignment,
                true
        );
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

    private void requireConsistentState(
            AssignmentOrderStateSnapshot order,
            OrderMatching matching,
            DeliveryAssignment previous
    ) {
        if (!matching.getOrderId().equals(order.orderId())) {
            throw new IllegalStateException(
                    "Matching belongs to another Order"
            );
        }

        if (order.status() == OrderStatus.CREATED) {
            boolean matchingAllowed =
                    matching.getStatus()
                            == OrderMatchingStatus.OFFERING
                            || matching.getStatus()
                            == OrderMatchingStatus.EXHAUSTED;

            if (previous != null || !matchingAllowed) {
                throw new IllegalStateException(
                        "CREATED Order has inconsistent Assignment state"
                );
            }

            return;
        }

        boolean consistent =
                previous != null
                        && previous.getStatus()
                        == DeliveryAssignmentStatus.ACTIVE
                        && previous.getPickedUpAt() == null
                        && previous.getOrderId()
                        .equals(order.orderId())
                        && matching.getStatus()
                        == OrderMatchingStatus.ASSIGNED;

        if (!consistent) {
            throw new IllegalStateException(
                    "ASSIGNED Order has inconsistent Assignment state"
            );
        }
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
                            order.receiverCustomerId(),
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