package com.project.order_and_delivery_management.assignment.internal.service;

import com.project.order_and_delivery_management.assignment.api.event.DeliveryAssignmentCancelledEvent;
import com.project.order_and_delivery_management.assignment.internal.config.AssignmentMatchingProperties;
import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryAssignment;
import com.project.order_and_delivery_management.assignment.internal.entity.OrderMatching;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.order_and_delivery_management.assignment.internal.repository.OrderMatchingRepository;
import com.project.order_and_delivery_management.commission.api.dto.request.SettleAssignmentCommissionCommand;
import com.project.order_and_delivery_management.commission.api.service.AssignmentCommissionService;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentCancelledBy;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentStatus;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.OrderMatchingStatus;
import com.project.order_and_delivery_management.core.constant.OrderStatus;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.order_and_delivery_management.order.api.service.OrderAssignmentService;
import com.project.order_and_delivery_management.user.api.service.ShipperAssignmentEligibilityService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;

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
        validateInput(assignmentId, orderId, shipperId);

        /*
         * Thứ tự khóa:
         * Order -> Shipper -> Matching -> Assignment.
         */
        AssignmentOrderStateSnapshot order =
                orderService.lockForAssignmentProcessing(orderId);

        shipperEligibilityService.lockForAssignment(shipperId);

        OrderMatching matching = matchingRepository
                .findByOrderIdForUpdate(orderId)
                .orElseThrow(() -> new IllegalStateException(
                        "Assignment OrderMatching does not exist"
                ));

        DeliveryAssignment assignment = assignmentRepository
                .findByIdAndShipperIdForUpdate(
                        assignmentId,
                        shipperId
                )
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.DELIVERY_ASSIGNMENT_NOT_FOUND
                ));

        requireRouting(
                assignmentId,
                orderId,
                shipperId,
                matching,
                assignment
        );

        if (assignment.getStatus()
                == DeliveryAssignmentStatus.CANCELLED) {
            if (assignment.getCancelledBy()
                    != DeliveryAssignmentCancelledBy.SHIPPER) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        ErrorCode.DELIVERY_ASSIGNMENT_CANCEL_NOT_ALLOWED
                );
            }

            return assignment;
        }

        if (assignment.getStatus()
                != DeliveryAssignmentStatus.ACTIVE) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.DELIVERY_ASSIGNMENT_CANCEL_NOT_ALLOWED
            );
        }

        /*
         * Chỉ Assignment chưa pickup mới được hủy và phân lại.
         * Sau pickup, Order đã chuyển PICKED_UP và Assignment
         * có pickedUpAt nên trả lỗi nghiệp vụ 409.
         */
        if (order.status() != OrderStatus.ASSIGNED
                || assignment.getPickedUpAt() != null) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.DELIVERY_ASSIGNMENT_CANCEL_NOT_ALLOWED
            );
        }

        if (matching.getStatus()
                != OrderMatchingStatus.ASSIGNED) {
            throw new IllegalStateException(
                    "Active Assignment has inconsistent Matching"
            );
        }

        Instant cancelledAt = Instant.now();

        boolean cancelled = assignment.cancelByShipper(
                cancelledAt,
                reason
        );

        if (!cancelled) {
            throw new IllegalStateException(
                    "Active Assignment was not cancelled"
            );
        }

        orderService.releaseForReassignment(orderId);

        boolean reassigned = matching.reassign(
                cancelledAt,
                cancelledAt.plus(properties.getSearchWindow())
        );

        if (!reassigned) {
            throw new IllegalStateException(
                    "Assigned Matching was not reopened"
            );
        }

        commissionService.release(
                new SettleAssignmentCommissionCommand(
                        assignment.getId(),
                        assignment.getOrderId(),
                        assignment.getShipperId(),
                        cancelledAt
                )
        );

        eventPublisher.publishEvent(
                new DeliveryAssignmentCancelledEvent(
                        assignment.getId(),
                        assignment.getOrderId(),
                        order.orderCode(),
                        assignment.getShipperId(),
                        order.customerId(),
                        order.receiverCustomerId(),
                        assignment.getCancelledBy(),
                        cancelledAt
                )
        );

        return assignment;
    }

    private void requireRouting(
            Long assignmentId,
            Long orderId,
            Long shipperId,
            OrderMatching matching,
            DeliveryAssignment assignment
    ) {
        boolean valid =
                Objects.equals(
                        assignment.getId(),
                        assignmentId
                )
                        && Objects.equals(
                        assignment.getOrderId(),
                        orderId
                )
                        && Objects.equals(
                        assignment.getShipperId(),
                        shipperId
                )
                        && Objects.equals(
                        matching.getOrderId(),
                        orderId
                );

        if (!valid) {
            throw new IllegalStateException(
                    "Assignment routing does not match stored state"
            );
        }
    }

    private void validateInput(
            Long assignmentId,
            Long orderId,
            Long shipperId
    ) {
        if (assignmentId == null || assignmentId <= 0
                || orderId == null || orderId <= 0
                || shipperId == null || shipperId <= 0) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }
}