package com.project.order_and_delivery_management.assignment.internal.mapper;

import com.project.order_and_delivery_management.assignment.api.dto.response.*;
import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryAssignment;
import com.project.order_and_delivery_management.assignment.internal.model.DeliveryProofSnapshot;
import com.project.order_and_delivery_management.cod.api.dto.response.CodAdvanceSnapshot;
import com.project.order_and_delivery_management.cod.api.dto.response.CodCollectionSnapshot;
import com.project.order_and_delivery_management.cod.api.dto.response.CodReturnSnapshot;
import com.project.order_and_delivery_management.core.constant.CodReceivableStatus;
import com.project.order_and_delivery_management.core.constant.OrderOutcomeType;
import com.project.order_and_delivery_management.order.api.dto.response.AssignedOrderSnapshot;
import com.project.order_and_delivery_management.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.order_and_delivery_management.settlement.api.dto.request.SettleAssignmentCommand;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperPublicSummary;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.time.Instant;
import java.util.List;

@Mapper(componentModel = "spring")
public interface DeliveryAssignmentMapper {

    @Mapping(target = "assignmentId", source = "assignment.id")
    @Mapping(target = "offerId", source = "assignment.offerId")
    @Mapping(target = "status", source = "assignment.status")
    @Mapping(target = "assignedAt", source = "assignment.assignedAt")
    @Mapping(target = "pickedUpAt", source = "assignment.pickedUpAt")
    @Mapping(target = "deliveryStartedAt", source = "assignment.deliveryStartedAt")
    @Mapping(target = "returnStartedAt", source = "assignment.returnStartedAt")
    @Mapping(target = "order", source = "order")
    @Mapping(target = "returnCashFlow", source = "returnCashFlow")
    ShipperAssignmentResponse toResponse(
            DeliveryAssignment assignment,
            AssignedOrderSnapshot order,
            CodReturnSnapshot returnCashFlow
    );

    @Mapping(target = "assignmentId", source = "assignmentId")
    @Mapping(target = "orderId", source = "orderId")
    @Mapping(target = "orderStatus", constant = "PICKED_UP")
    @Mapping(target = "pickedUpAt", source = "pickedUpAt")
    @Mapping(target = "advanceId", source = "advance.advanceId")
    @Mapping(target = "advancedAmount", source = "advance.amount")
    @Mapping(target = "currency", source = "advance.currency")
    @Mapping(
            target = "proofIds",
            source = "proofs",
            qualifiedByName = "toProofIds"
    )
    @Mapping(
            target = "senderCollectionId",
            source = "senderCollection.collectionId"
    )
    @Mapping(
            target = "senderCollectionAmount",
            source = "senderCollection.amount"
    )
    @Mapping(
            target = "senderCollectedAt",
            source = "senderCollection.collectedAt"
    )
    ShipperPickupResponse toPickupResponse(
            Long assignmentId,
            Long orderId,
            Instant pickedUpAt,
            CodAdvanceSnapshot advance,
            CodCollectionSnapshot senderCollection,
            List<DeliveryProofSnapshot> proofs
    );

    @Mapping(target = "receiverCollectionId", source = "collectionId")
    @Mapping(target = "receiverCollectionAmount", source = "amount")
    @Mapping(target = "receiverCollectedAt", source = "collectedAt")
    ShipperReceiverCollectionResponse toReceiverCollectionResponse(
            CodCollectionSnapshot collection
    );

    @Named("toProofIds")
    default List<Long> toProofIds(List<DeliveryProofSnapshot> proofs) {
        return proofs.stream()
                .map(DeliveryProofSnapshot::proofId)
                .toList();
    }

    @Mapping(
            target = "assignmentId",
            source = "id"
    )
    ShipperAssignmentCancellationResponse toCancellationResponse(
            DeliveryAssignment assignment
    );

    @Mapping(target = "assignmentId", source = "assignmentId")
    @Mapping(target = "orderId", source = "orderId")
    @Mapping(target = "orderStatus", constant = "IN_DELIVERY")
    @Mapping(target = "deliveryStartedAt", source = "deliveryStartedAt")
    ShipperDeliveryStartResponse toDeliveryStartResponse(
            Long assignmentId,
            Long orderId,
            Instant deliveryStartedAt
    );

    @Mapping(target = "assignmentId", source = "assignment.id")
    @Mapping(target = "orderId", source = "orderId")
    @Mapping(target = "orderStatus", constant = "DELIVERED")
    @Mapping(target = "assignmentStatus", source = "assignment.status")
    @Mapping(target = "deliveredAt", source = "deliveredAt")
    @Mapping(
            target = "proofIds",
            source = "proofs",
            qualifiedByName = "toProofIds"
    )
    @Mapping(target = "receivableStatus", source = "receivableStatus")
    ShipperDeliveryCompletionResponse toDeliveryCompletionResponse(
            DeliveryAssignment assignment,
            Long orderId,
            Instant deliveredAt,
            List<DeliveryProofSnapshot> proofs,
            CodReceivableStatus receivableStatus
    );

    @Mapping(target = "assignmentId", source = "assignment.id")
    @Mapping(target = "orderId", source = "order.orderId")
    @Mapping(target = "orderStatus", source = "order.status")
    @Mapping(target = "assignmentStatus", source = "assignment.status")
    @Mapping(target = "failureReason", source = "order.deliveryFailureReason")
    @Mapping(target = "failureNote", source = "order.deliveryFailureNote")
    @Mapping(target = "returnStartedAt", source = "order.returnStartedAt")
    @Mapping(target = "returnedAt", source = "order.returnedAt")
    @Mapping(target = "returnCashFlow", source = "cashFlow")
    @Mapping(
            target = "failureProofIds",
            source = "failureProofs",
            qualifiedByName = "toProofIds"
    )
    @Mapping(
            target = "returnProofIds",
            source = "returnProofs",
            qualifiedByName = "toProofIds"
    )
    ShipperReturnResponse toReturnResponse(
            DeliveryAssignment assignment,
            AssignmentOrderStateSnapshot order,
            CodReturnSnapshot cashFlow,
            List<DeliveryProofSnapshot> failureProofs,
            List<DeliveryProofSnapshot> returnProofs
    );

    @Mapping(target = "orderId", source = "assignment.orderId")
    @Mapping(target = "assignmentId", source = "assignment.id")
    @Mapping(target = "shipperId", source = "assignment.shipperId")
    @Mapping(target = "status", source = "assignment.status")
    @Mapping(target = "assignedAt", source = "assignment.assignedAt")
    @Mapping(target = "changed", source = "changed")
    AdminManualAssignmentResponse toAdminManualResponse(
            DeliveryAssignment assignment,
            boolean changed
    );

    @Mapping(target = "assignmentId", source = "assignment.id")
    @Mapping(target = "offerId", source = "assignment.offerId")
    @Mapping(target = "shipper", source = "shipper")
    @Mapping(target = "status", source = "assignment.status")
    @Mapping(target = "assignedAt", source = "assignment.assignedAt")
    @Mapping(target = "pickedUpAt", source = "assignment.pickedUpAt")
    @Mapping(
            target = "deliveryStartedAt",
            source = "assignment.deliveryStartedAt"
    )
    @Mapping(
            target = "returnStartedAt",
            source = "assignment.returnStartedAt"
    )
    @Mapping(target = "endedAt", source = "assignment.endedAt")
    @Mapping(target = "cancelledBy", source = "assignment.cancelledBy")
    @Mapping(
            target = "cancellationReason",
            source = "assignment.cancellationReason"
    )
    AdminOrderAssignmentResponse toAdminOrderAssignmentResponse(
            DeliveryAssignment assignment,
            ShipperPublicSummary shipper
    );

    @Mapping(
            target = "assignmentId",
            source = "assignment.id"
    )
    @Mapping(
            target = "orderId",
            source = "order.orderId"
    )
    @Mapping(
            target = "shipperId",
            source = "assignment.shipperId"
    )
    @Mapping(target = "outcome", source = "outcome")
    @Mapping(target = "settledAt", source = "settledAt")
    SettleAssignmentCommand toSettlementCommand(
            DeliveryAssignment assignment,
            AssignmentOrderStateSnapshot order,
            OrderOutcomeType outcome,
            Instant settledAt
    );

    @Mapping(target = "assignmentId", source = "id")
    @Mapping(target = "completedAt", source = "endedAt")
    CompletedAssignmentSnapshot toCompletedAssignmentSnapshot(
            DeliveryAssignment assignment
    );

}