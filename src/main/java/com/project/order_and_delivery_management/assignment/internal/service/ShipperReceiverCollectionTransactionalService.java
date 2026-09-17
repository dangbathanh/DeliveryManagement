package com.project.order_and_delivery_management.assignment.internal.service;

import com.project.order_and_delivery_management.assignment.api.dto.response.ShipperReceiverCollectionResponse;
import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryAssignment;
import com.project.order_and_delivery_management.assignment.internal.mapper.DeliveryAssignmentMapper;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.order_and_delivery_management.cod.api.dto.request.RecordCodCollectionCommand;
import com.project.order_and_delivery_management.cod.api.dto.response.CodCollectionSnapshot;
import com.project.order_and_delivery_management.cod.api.service.CodCollectionService;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentStatus;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.OrderStatus;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.order_and_delivery_management.order.api.service.OrderAssignmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ShipperReceiverCollectionTransactionalService {

    private final OrderAssignmentService orderService;
    private final DeliveryAssignmentRepository assignmentRepository;
    private final CodCollectionService codCollectionService;
    private final DeliveryAssignmentMapper assignmentMapper;

    @Transactional
    public ShipperReceiverCollectionResponse confirm(
            Long assignmentId,
            Long orderId,
            Long shipperId
    ) {
        // Order → Assignment → COD receivable → Advance → Collection.
        AssignmentOrderStateSnapshot order =
                orderService.lockForAssignmentProcessing(orderId);

        DeliveryAssignment assignment = assignmentRepository
                .findByIdAndShipperIdForUpdate(assignmentId, shipperId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.DELIVERY_ASSIGNMENT_NOT_FOUND
                ));

        boolean routingMatches =
                Objects.equals(order.orderId(), orderId)
                        && Objects.equals(assignment.getId(), assignmentId)
                        && Objects.equals(assignment.getOrderId(), orderId)
                        && Objects.equals(assignment.getShipperId(), shipperId);

        if (!routingMatches) {
            throw new IllegalStateException(
                    "Receiver collection routing does not match Assignment"
            );
        }

        boolean collectionOrderStatusAllowed =
                order.status() == OrderStatus.PICKED_UP
                        || order.status() == OrderStatus.IN_DELIVERY;

        if (assignment.getStatus() != DeliveryAssignmentStatus.ACTIVE
                || !collectionOrderStatusAllowed) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.DELIVERY_RECEIVER_COLLECTION_NOT_ALLOWED
            );
        }

        if (assignment.getPickedUpAt() == null) {
            throw new IllegalStateException(
                    "PICKED_UP Order has Assignment without pickup time"
            );
        }

        CodCollectionSnapshot collection =
                codCollectionService.recordReceiverCollection(
                        new RecordCodCollectionCommand(
                                orderId,
                                assignmentId,
                                shipperId,
                                Instant.now().truncatedTo(ChronoUnit.MICROS)
                        )
                );

        return assignmentMapper.toReceiverCollectionResponse(collection);
    }
}