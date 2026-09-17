package com.project.order_and_delivery_management.assignment.internal.service.impl;

import com.project.order_and_delivery_management.assignment.api.dto.request.FailDeliveryRequest;
import com.project.order_and_delivery_management.assignment.api.dto.response.*;
import com.project.order_and_delivery_management.assignment.api.service.ShipperAssignmentService;
import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryAssignment;
import com.project.order_and_delivery_management.assignment.internal.mapper.DeliveryAssignmentMapper;
import com.project.order_and_delivery_management.assignment.internal.model.ShipperDeliveryCompletionResult;
import com.project.order_and_delivery_management.assignment.internal.model.ShipperPickupResult;
import com.project.order_and_delivery_management.assignment.internal.model.ShipperReturnResult;
import com.project.order_and_delivery_management.assignment.internal.model.StagedDeliveryProofImage;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryAssignmentRoutingProjection;
import com.project.order_and_delivery_management.assignment.internal.service.*;
import com.project.order_and_delivery_management.cod.api.dto.response.CodReturnSnapshot;
import com.project.order_and_delivery_management.cod.api.service.CodReturnService;
import com.project.order_and_delivery_management.core.constant.*;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.order.api.dto.response.AssignedOrderSnapshot;
import com.project.order_and_delivery_management.order.api.service.OrderAssignmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ShipperAssignmentServiceImpl
        implements ShipperAssignmentService {

    private final DeliveryAssignmentRepository assignmentRepository;
    private final OrderAssignmentService orderService;
    private final ShipperAssignmentCancellationTransactionalService
            cancellationService;
    private final ShipperPickupTransactionalService pickupService;
    private final ShipperReceiverCollectionTransactionalService receiverCollectionService;
    private final ShipperDeliveryStartTransactionalService
            deliveryStartService;
    private final ShipperDeliveryCompletionTransactionalService
            deliveryCompletionService;
    private final DeliveryProofOperationService proofOperationService;
    private final ShipperReturnTransactionalService returnService;
    private final CodReturnService codReturnService;

    private final DeliveryAssignmentMapper assignmentMapper;

    @Override
    @Transactional(
            readOnly = true,
            isolation = Isolation.REPEATABLE_READ
    )
    public ShipperAssignmentResponse getCurrentAssignment(
            Long shipperId
    ) {
        validateShipperId(shipperId);

        DeliveryAssignment assignment =
                assignmentRepository
                        .findByShipperIdAndStatus(
                                shipperId,
                                DeliveryAssignmentStatus.ACTIVE
                        )
                        .orElseThrow(() -> new BusinessException(
                                HttpStatus.NOT_FOUND,
                                ErrorCode.DELIVERY_ASSIGNMENT_NOT_FOUND
                        ));

        AssignedOrderSnapshot order =
                orderService.getAssignedOrder(
                        assignment.getOrderId()
                );

        if (!Objects.equals(
                assignment.getOrderId(),
                order.orderId()
        )) {
            throw new IllegalStateException(
                    "Assignment does not match assigned Order snapshot"
            );
        }

        CodReturnSnapshot returnCashFlow = null;

        if (order.status() == OrderStatus.RETURNING) {
            returnCashFlow = codReturnService.getForAssignment(
                    order.orderId(),
                    assignment.getId(),
                    shipperId);

            if (returnCashFlow.receivableStatus() != CodReceivableStatus.RETURNING
                    || returnCashFlow.completedAt() != null) {
                throw new IllegalStateException(
                        "Current Assignment and COD return states differ");
            }

            boolean timelineMatches = Objects.equals(
                    assignment.getReturnStartedAt(), order.returnStartedAt())
                    && Objects.equals(order.returnStartedAt(), returnCashFlow.startedAt());

            if (!timelineMatches || order.returnStartedAt() == null) {
                throw new IllegalStateException(
                        "Current Assignment return timestamps differ");
            }

            boolean pricingMatches = Objects.equals(
                    order.returnFeeAmount(), returnCashFlow.returnFeeAmount())
                    && Objects.equals(order.currency(), returnCashFlow.currency())
                    && order.returnFeePayer() == ShippingFeePayer.SENDER;

            if (!pricingMatches) {
                throw new IllegalStateException(
                        "Current Assignment return pricing differs");
            }
        }

        return assignmentMapper.toResponse(assignment, order, returnCashFlow);
    }

    @Override
    public ShipperAssignmentCancellationResponse cancelAssignment(
            Long shipperId,
            Long assignmentId,
            String reason
    ) {
        validateShipperId(shipperId);
        validateAssignmentId(assignmentId);

        DeliveryAssignmentRoutingProjection routing =
                assignmentRepository
                        .findRoutingByIdAndShipperId(
                                assignmentId,
                                shipperId
                        )
                        .orElseThrow(() -> new BusinessException(
                                HttpStatus.NOT_FOUND,
                                ErrorCode.DELIVERY_ASSIGNMENT_NOT_FOUND
                        ));

        DeliveryAssignment assignment =
                cancellationService.cancel(
                        routing.getAssignmentId(),
                        routing.getOrderId(),
                        routing.getShipperId(),
                        reason
                );

        return assignmentMapper.toCancellationResponse(
                assignment
        );
    }

    @Override
    public ShipperPickupResponse confirmPickup(
            Long shipperId,
            Long assignmentId,
            List<MultipartFile> proofImages
    ) {
        DeliveryAssignmentRoutingProjection routing =
                requireRouting(shipperId, assignmentId);

        ShipperPickupResult result = proofOperationService.execute(
                routing.getOrderId(),
                assignmentId,
                shipperId,
                DeliveryProofType.PICKUP,
                proofImages,
                images -> pickupService.confirm(
                        assignmentId, routing.getOrderId(), shipperId, images),
                ShipperPickupResult::newlyPickedUp);

        return result.response();
    }

    @Override
    public ShipperReceiverCollectionResponse confirmReceiverCollection(
            Long shipperId,
            Long assignmentId
    ) {
        validateShipperId(shipperId);
        validateAssignmentId(assignmentId);

        DeliveryAssignmentRoutingProjection routing = assignmentRepository
                .findRoutingByIdAndShipperId(assignmentId, shipperId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.DELIVERY_ASSIGNMENT_NOT_FOUND
                ));

        return receiverCollectionService.confirm(
                routing.getAssignmentId(),
                routing.getOrderId(),
                routing.getShipperId()
        );
    }

    @Override
    public ShipperDeliveryStartResponse startDelivery(
            Long shipperId,
            Long assignmentId
    ) {
        validateShipperId(shipperId);
        validateAssignmentId(assignmentId);

        DeliveryAssignmentRoutingProjection routing =
                assignmentRepository
                        .findRoutingByIdAndShipperId(
                                assignmentId,
                                shipperId
                        )
                        .orElseThrow(() -> new BusinessException(
                                HttpStatus.NOT_FOUND,
                                ErrorCode.DELIVERY_ASSIGNMENT_NOT_FOUND
                        ));

        return deliveryStartService.start(
                routing.getAssignmentId(),
                routing.getOrderId(),
                routing.getShipperId()
        );
    }

    @Override
    public ShipperDeliveryCompletionResponse completeDelivery(
            Long shipperId,
            Long assignmentId,
            List<MultipartFile> proofImages
    ) {
        DeliveryAssignmentRoutingProjection routing =
                requireRouting(shipperId, assignmentId);

        ShipperDeliveryCompletionResult result = proofOperationService.execute(
                routing.getOrderId(),
                assignmentId,
                shipperId,
                DeliveryProofType.DELIVERY,
                proofImages,
                images -> deliveryCompletionService.complete(
                        assignmentId, routing.getOrderId(), shipperId, images),
                ShipperDeliveryCompletionResult::newlyCompleted);

        return result.response();
    }

    @Override
    public ShipperReturnResponse failDelivery(
            Long shipperId,
            Long assignmentId,
            FailDeliveryRequest request,
            List<MultipartFile> proofImages
    ) {
        DeliveryAssignmentRoutingProjection routing =
                requireRouting(shipperId, assignmentId);

        if (request == null || request.reason() == null) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, ErrorCode.VALIDATE_ERROR);
        }

        if (request.note() != null
                && request.note().length()
                > BaseConstant.DELIVERY_FAILURE_NOTE_MAX_LENGTH) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, ErrorCode.VALIDATE_ERROR);
        }

        ShipperReturnResult result = proofOperationService.execute(
                routing.getOrderId(),
                assignmentId,
                shipperId,
                DeliveryProofType.DELIVERY_FAILED,
                proofImages,
                images -> returnService.failDelivery(
                        routing.getOrderId(),
                        assignmentId,
                        shipperId,
                        request,
                        images),
                ShipperReturnResult::newlyRecorded);

        return result.response();
    }

    @Override
    public ShipperReturnResponse completeReturn(
            Long shipperId,
            Long assignmentId,
            List<MultipartFile> proofImages
    ) {
        DeliveryAssignmentRoutingProjection routing =
                requireRouting(shipperId, assignmentId);

        ShipperReturnResult result = proofOperationService.execute(
                routing.getOrderId(),
                assignmentId,
                shipperId,
                DeliveryProofType.RETURN,
                proofImages,
                images -> returnService.completeReturn(
                        routing.getOrderId(), assignmentId, shipperId, images),
                ShipperReturnResult::newlyRecorded);

        return result.response();
    }

    private void validateAssignmentId(Long assignmentId) {
        if (assignmentId == null || assignmentId <= 0) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }

    private void validateShipperId(Long shipperId) {
        if (shipperId == null || shipperId <= 0) {
            throw new IllegalArgumentException(
                    "Shipper ID must be greater than zero"
            );
        }
    }

    private DeliveryAssignmentRoutingProjection requireRouting(
            Long shipperId,
            Long assignmentId
    ) {
        validateShipperId(shipperId);
        validateAssignmentId(assignmentId);

        return assignmentRepository
                .findRoutingByIdAndShipperId(assignmentId, shipperId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.DELIVERY_ASSIGNMENT_NOT_FOUND));
    }

}