package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.api.event.DeliveryAssignmentCancelledEvent;
import com.project.delivery.assignment.internal.config.AssignmentMatchingProperties;
import com.project.delivery.assignment.internal.entity.DeliveryAssignment;
import com.project.delivery.assignment.internal.entity.OrderMatching;
import com.project.delivery.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.delivery.assignment.internal.repository.OrderMatchingRepository;
import com.project.delivery.commission.api.dto.request.SettleAssignmentCommissionCommand;
import com.project.delivery.commission.api.service.AssignmentCommissionService;
import com.project.delivery.core.constant.DeliveryAssignmentCancelledBy;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.delivery.order.api.service.OrderAssignmentService;
import com.project.delivery.shipper.api.service.ShipperAssignmentEligibilityService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class ShipperAssignmentCancellationTransactionalService {

    private final OrderAssignmentService orderService;
    private final ShipperAssignmentEligibilityService
            shipperEligibilityService;
    private final OrderMatchingRepository matchingRepository;
    private final DeliveryAssignmentRepository assignmentRepository;
    private final AssignmentMatchingProperties properties;
    private final ApplicationEventPublisher eventPublisher;
    private final AssignmentCommissionService commissionService;

    @Transactional
    public DeliveryAssignment cancel(
            Long assignmentId,
            Long orderId,
            Long shipperId,
            String reason
    ) {
        AssignmentOrderStateSnapshot order = orderService.lockForAssignmentProcessing(orderId);
        shipperEligibilityService.lockForAssignment(shipperId);

        DeliveryAssignment assignment = assignmentRepository
                .findByIdAndShipperIdForUpdate(assignmentId, shipperId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.DELIVERY_ASSIGNMENT_NOT_FOUND
                ));

        if (assignment.getStatus() == DeliveryAssignmentStatus.CANCELLED
                && assignment.getCancelledBy() == DeliveryAssignmentCancelledBy.SHIPPER) {
            return assignment;
        }

        if (assignment.getStatus() != DeliveryAssignmentStatus.ACTIVE || order.status() != OrderStatus.ASSIGNED) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.DELIVERY_ASSIGNMENT_CANCEL_NOT_ALLOWED
            );
        }

        OrderMatching matching = matchingRepository.findByOrderIdForUpdate(orderId)
                .orElseThrow(() -> new IllegalStateException("Order " + orderId + " has no Matching"));

        AssignmentStateGuard.requireConsistent(order, matching, assignment);

        Instant cancelledAt = Instant.now();

        assignment.cancelByShipper(cancelledAt, reason);
        orderService.releaseForReassignment(orderId);
        matching.reassign(cancelledAt, cancelledAt.plus(properties.getSearchWindow()));

        commissionService.release(new SettleAssignmentCommissionCommand(
                assignmentId,
                orderId,
                shipperId,
                cancelledAt
        ));

        eventPublisher.publishEvent(new DeliveryAssignmentCancelledEvent(
                assignmentId,
                orderId,
                order.orderCode(),
                shipperId,
                order.customerId(),
                assignment.getCancelledBy(),
                cancelledAt
        ));

        return assignment;
    }
}
