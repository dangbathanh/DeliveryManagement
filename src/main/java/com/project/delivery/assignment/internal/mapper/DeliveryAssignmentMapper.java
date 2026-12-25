package com.project.delivery.assignment.internal.mapper;

import com.project.delivery.assignment.api.dto.response.*;
import com.project.delivery.assignment.internal.entity.DeliveryAssignment;
import com.project.delivery.assignment.internal.model.DeliveryProofSnapshot;
import com.project.delivery.core.constant.OrderOutcomeType;
import com.project.delivery.order.api.dto.response.AssignedOrderSnapshot;
import com.project.delivery.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.delivery.order.api.dto.response.ExpectedOrderCashFlowResponse;
import com.project.delivery.order.api.dto.response.OfferOrderPreview;
import com.project.delivery.order.api.dto.response.OrderAddressResponse;
import com.project.delivery.order.api.dto.response.OrderDeliveryFailureResponse;
import com.project.delivery.order.api.dto.response.OrderGoodsResponse;
import com.project.delivery.settlement.api.dto.request.SettleAssignmentCommand;
import com.project.delivery.shipper.api.dto.response.ShipperPublicSummary;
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
    @Mapping(target = "pickupArrivedAt", source = "assignment.pickupArrivedAt")
    @Mapping(target = "pickedUpAt", source = "assignment.pickedUpAt")
    @Mapping(target = "deliveryStartedAt", source = "assignment.deliveryStartedAt")
    @Mapping(target = "deliveryArrivedAt", source = "assignment.deliveryArrivedAt")
    @Mapping(target = "returnStartedAt", source = "assignment.returnStartedAt")
    @Mapping(target = "order", source = "order")
    @Mapping(target = "cashFlow", source = "cashFlow")
    @Mapping(target = "returnObligation", source = "returnObligation")
    ShipperAssignmentResponse toResponse(
            DeliveryAssignment assignment,
            AssignedOrderSnapshot order,
            AssignmentCashFlowResponse cashFlow,
            ReturnCashObligationResponse returnObligation
    );

    @Mapping(target = "from", source = "order", qualifiedByName = "toFrom")
    @Mapping(target = "to", source = "order", qualifiedByName = "toTo")
    @Mapping(target = "goods", source = "order", qualifiedByName = "toGoods")
    @Mapping(target = "shippingFee", source = "order", qualifiedByName = "toShippingFee")
    @Mapping(target = "expectedCash", source = "expectedCashFlow")
    @Mapping(target = "deliveryFailure", source = "order", qualifiedByName = "toDeliveryFailure")
    ShipperOrderResponse toOrderResponse(AssignedOrderSnapshot order);

    @Mapping(target = "status", ignore = true)
    @Mapping(target = "from", ignore = true)
    @Mapping(target = "to", ignore = true)
    @Mapping(target = "goods", source = "order", qualifiedByName = "toPreviewGoods")
    @Mapping(target = "goodsCollectionAmount", source = "expectedCashFlow.expectedAdvanceAmount")
    @Mapping(target = "shippingFee", source = "order", qualifiedByName = "toPreviewShippingFee")
    @Mapping(target = "expectedCash", source = "expectedCashFlow")
    @Mapping(target = "notes", ignore = true)
    @Mapping(target = "deliveryFailure", ignore = true)
    ShipperOrderResponse toCancelledOrderResponse(OfferOrderPreview order);

    @Mapping(target = "assignmentId", source = "assignment.id")
    @Mapping(target = "status", source = "assignment.status")
    @Mapping(target = "assignedAt", source = "assignment.assignedAt")
    @Mapping(target = "endedAt", source = "assignment.endedAt")
    @Mapping(target = "order", source = "order")
    ShipperAssignmentHistorySummaryResponse toHistorySummary(DeliveryAssignment assignment, OfferOrderPreview order);

    @Mapping(target = "advance", source = "expectedAdvanceAmount")
    @Mapping(target = "collectFromSender", source = "expectedSenderCollectionAmount")
    @Mapping(target = "collectFromReceiver", source = "expectedReceiverCollectionAmount")
    ExpectedCashResponse toExpectedCash(ExpectedOrderCashFlowResponse cashFlow);

    @Named("toFrom")
    @Mapping(target = "name", source = "senderName")
    @Mapping(target = "phone", source = "senderPhone")
    @Mapping(target = "address", source = "pickupAddress")
    @Mapping(target = "latitude", source = "pickupLatitude")
    @Mapping(target = "longitude", source = "pickupLongitude")
    OrderAddressResponse toFrom(AssignedOrderSnapshot order);

    @Named("toTo")
    @Mapping(target = "name", source = "receiverName")
    @Mapping(target = "phone", source = "receiverPhone")
    @Mapping(target = "address", source = "deliveryAddress")
    @Mapping(target = "latitude", source = "deliveryLatitude")
    @Mapping(target = "longitude", source = "deliveryLongitude")
    OrderAddressResponse toTo(AssignedOrderSnapshot order);

    @Named("toGoods")
    @Mapping(target = "type", source = "goodsType")
    @Mapping(target = "weightTier", source = "goodsWeightTier")
    @Mapping(target = "declaredValue", source = "declaredGoodsValue")
    @Mapping(target = "description", source = "goodsDescription")
    OrderGoodsResponse toGoods(AssignedOrderSnapshot order);

    @Named("toPreviewGoods")
    @Mapping(target = "type", source = "goodsType")
    @Mapping(target = "weightTier", source = "goodsWeightTier")
    @Mapping(target = "declaredValue", ignore = true)
    @Mapping(target = "description", source = "goodsDescription")
    OrderGoodsResponse toPreviewGoods(OfferOrderPreview order);

    @Named("toShippingFee")
    @Mapping(target = "payer", source = "shippingFeePayer")
    @Mapping(target = "paymentMethod", source = "shippingFeePaymentMethod")
    @Mapping(target = "payable", source = "payableShippingFee")
    ShipperOrderResponse.ShipperOrderShippingFee toShippingFee(AssignedOrderSnapshot order);

    @Named("toPreviewShippingFee")
    @Mapping(target = "payer", source = "shippingFeePayer")
    @Mapping(target = "paymentMethod", source = "shippingFeePaymentMethod")
    @Mapping(target = "payable", source = "payableShippingFee")
    ShipperOrderResponse.ShipperOrderShippingFee toPreviewShippingFee(OfferOrderPreview order);

    @Named("toDeliveryFailure")
    default OrderDeliveryFailureResponse toDeliveryFailure(AssignedOrderSnapshot order) {
        if (order.deliveryFailureReason() == null) {
            return null;
        }

        return new OrderDeliveryFailureResponse(
                order.deliveryFailureReason(),
                order.deliveryFailureNote(),
                order.returnStartedAt(),
                order.returnedAt()
        );
    }

    @Mapping(target = "assignmentId", source = "assignmentId")
    @Mapping(target = "orderId", source = "orderId")
    @Mapping(target = "orderStatus", constant = "PICKED_UP")
    @Mapping(target = "pickedUpAt", source = "pickedUpAt")
    @Mapping(
            target = "proofIds",
            source = "proofs",
            qualifiedByName = "toProofIds"
    )
    @Mapping(target = "cashFlow", source = "cashFlow")
    ShipperPickupResponse toPickupResponse(
            Long assignmentId,
            Long orderId,
            Instant pickedUpAt,
            List<DeliveryProofSnapshot> proofs,
            AssignmentCashFlowResponse cashFlow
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

    @Mapping(target = "assignmentId", source = "id")
    ShipperArrivalResponse toArrivalResponse(DeliveryAssignment assignment);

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
    @Mapping(target = "cashFlow", source = "cashFlow")
    ShipperDeliveryCompletionResponse toDeliveryCompletionResponse(
            DeliveryAssignment assignment,
            Long orderId,
            Instant deliveredAt,
            List<DeliveryProofSnapshot> proofs,
            AssignmentCashFlowResponse cashFlow
    );

    @Mapping(target = "assignmentId", source = "assignment.id")
    @Mapping(target = "orderId", source = "order.orderId")
    @Mapping(target = "orderStatus", source = "order.status")
    @Mapping(target = "assignmentStatus", source = "assignment.status")
    @Mapping(target = "failureReason", source = "order.deliveryFailureReason")
    @Mapping(target = "failureNote", source = "order.deliveryFailureNote")
    @Mapping(target = "returnStartedAt", source = "order.returnStartedAt")
    @Mapping(target = "returnedAt", source = "order.returnedAt")
    @Mapping(target = "returnObligation", source = "returnObligation")
    @Mapping(target = "cashFlow", source = "cashFlow")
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
            ReturnCashObligationResponse returnObligation,
            AssignmentCashFlowResponse cashFlow,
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
    @Mapping(target = "pickupArrivedAt", source = "assignment.pickupArrivedAt")
    @Mapping(target = "pickedUpAt", source = "assignment.pickedUpAt")
    @Mapping(
            target = "deliveryStartedAt",
            source = "assignment.deliveryStartedAt"
    )
    @Mapping(target = "deliveryArrivedAt", source = "assignment.deliveryArrivedAt")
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