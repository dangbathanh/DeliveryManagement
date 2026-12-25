package com.project.delivery.order.internal.mapper;

import com.project.delivery.assignment.api.dto.response.OrderMatchingView;
import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.OrderMatchingDisplayState;
import com.project.delivery.order.api.dto.request.CreateCustomerOrderRequest;
import com.project.delivery.order.api.dto.response.*;
import com.project.delivery.order.internal.entity.Order;
import com.project.delivery.pricing.api.dto.response.ShippingQuote;
import com.project.delivery.routing.api.dto.RouteCalculationResult;
import com.project.delivery.shipper.api.dto.response.ShipperPublicSummary;
import com.project.delivery.voucher.api.dto.response.VoucherDiscountEstimate;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface OrderMapper {

    default CustomerOrderEstimateResponse toEstimateResponse(
            RouteCalculationResult route,
            ShippingQuote quote,
            VoucherDiscountEstimate voucher
    ) {
        return new CustomerOrderEstimateResponse(
                route.distanceMeters(),
                route.durationSeconds(),
                new EstimatedShippingFeeResponse(
                        quote.grossShippingFee(),
                        voucher.discountAmount(),
                        voucher.payableShippingFee(),
                        quote.returnFeeAmount()
                ),
                voucher.voucherCode()
        );
    }

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "orderCode", source = "orderCode")
    @Mapping(target = "customerId", source = "customerId")
    @Mapping(target = "idempotencyKey", source = "idempotencyKey")
    @Mapping(target = "requestHash", source = "requestHash")
    @Mapping(target = "status", constant = "CREATED")
    @Mapping(target = "serviceType", source = "request.serviceType")
    @Mapping(target = "goodsType", source = "request.goods.type")
    @Mapping(target = "goodsWeightTier", source = "request.goods.weightTier")
    @Mapping(target = "goodsDescription", source = "request.goods.description", qualifiedByName = "normalizeNullable")
    @Mapping(target = "notes", source = "request.notes", qualifiedByName = "normalizeNullable")
    @Mapping(target = "senderName", source = "request.from.name", qualifiedByName = "trim")
    @Mapping(target = "senderPhone", source = "request.from.phone", qualifiedByName = "trim")
    @Mapping(target = "pickupAddress", source = "request.from.address", qualifiedByName = "trim")
    @Mapping(target = "pickupLatitude", source = "request.from.latitude")
    @Mapping(target = "pickupLongitude", source = "request.from.longitude")
    @Mapping(target = "receiverName", source = "request.to.name", qualifiedByName = "trim")
    @Mapping(target = "receiverPhone", source = "request.to.phone", qualifiedByName = "trim")
    @Mapping(target = "deliveryAddress", source = "request.to.address", qualifiedByName = "trim")
    @Mapping(target = "deliveryLatitude", source = "request.to.latitude")
    @Mapping(target = "deliveryLongitude", source = "request.to.longitude")
    @Mapping(target = "distanceMeters", source = "route.distanceMeters")
    @Mapping(target = "pricingRateCardId", source = "quote.rateCardId")
    @Mapping(target = "grossShippingFee", source = "quote.grossShippingFee")
    @Mapping(target = "shippingDiscountAmount", constant = "0L")
    @Mapping(target = "payableShippingFee", source = "quote.grossShippingFee")
    @Mapping(
            target = "declaredGoodsValue",
            source = "request.goods.declaredValue"
    )
    @Mapping(
            target = "goodsCollectionAmount",
            source = "request.goodsCollectionAmount"
    )
    @Mapping(
            target = "shippingFeePayer",
            source = "request.shippingFee.payer"
    )
    @Mapping(
            target = "shippingFeePaymentMethod",
            source = "request.shippingFee.paymentMethod"
    )
    @Mapping(target = "returnFeeAmount", source = "quote.returnFeeAmount")
    Order toEntity(
            String orderCode,
            Long customerId,
            String idempotencyKey,
            String requestHash,
            CreateCustomerOrderRequest request,
            RouteCalculationResult route,
            ShippingQuote quote
    );

    @Mapping(target = "from", source = "order", qualifiedByName = "toFrom")
    @Mapping(target = "to", source = "order", qualifiedByName = "toTo")
    @Mapping(target = "goods", source = "order", qualifiedByName = "toGoods")
    @Mapping(target = "shippingFee", source = "order", qualifiedByName = "toShippingFee")
    @Mapping(target = "deliveryFailure", source = "order", qualifiedByName = "toDeliveryFailure")
    @Mapping(target = "matching", source = "matching")
    OrderResponse toResponse(
            Order order,
            OrderMatchingView matching
    );

    default OrderResponse toResponse(Order order) {
        return toResponse(order, null);
    }

    @Mapping(target = "matchingState", source = "matchingState")
    CustomerOrderSummaryResponse toSummaryResponse(
            Order order,
            OrderMatchingDisplayState matchingState
    );

    @Mapping(target = "orderId", source = "id")
    @Mapping(target = "expectedCashFlow", source = "order", qualifiedByName = "toExpectedCashFlowResponse")
    @Mapping(target = "currency", constant = BaseConstant.VND_CURRENCY)
    AssignmentOrderStateSnapshot toAssignmentOrderStateSnapshot(Order order);

    @Mapping(target = "orderId", source = "id")
    @Mapping(target = "expectedCashFlow", source = "order", qualifiedByName = "toExpectedCashFlowResponse")
    @Mapping(target = "currency", constant = BaseConstant.VND_CURRENCY)
    OfferOrderPreview toOfferOrderPreview(Order order);

    @Mapping(target = "orderId", source = "id")
    @Mapping(target = "expectedCashFlow", source = "order", qualifiedByName = "toExpectedCashFlowResponse")
    OfferOrderSnapshot toOfferOrderSnapshot(Order order);

    @Mapping(target = "orderId", source = "id")
    @Mapping(target = "expectedCashFlow", source = "order", qualifiedByName = "toExpectedCashFlowResponse")
    @Mapping(target = "currency", constant = BaseConstant.VND_CURRENCY)
    AssignedOrderSnapshot toAssignedOrderSnapshot(Order order);

    @Mapping(target = "orderId", source = "id")
    @Mapping(target = "payerCustomerId", source = "customerId")
    @Mapping(
            target = "shippingFeeAmount",
            source = "payableShippingFee"
    )
    @Mapping(target = "currency", constant = BaseConstant.VND_CURRENCY)
    OnlinePaymentOrderSnapshot toOnlinePaymentSnapshot(Order order);

    @Named("toExpectedCashFlowResponse")
    default ExpectedOrderCashFlowResponse toExpectedCashFlowResponse(
            Order order
    ) {
        return new ExpectedOrderCashFlowResponse(
                order.calculateExpectedAdvanceAmount(),
                order.calculateExpectedSenderCollectionAmount(),
                order.calculateExpectedReceiverCollectionAmount(),
                order.calculateExpectedShipperShippingFeeAmount(),
                order.calculateExpectedPlatformShippingSubsidyAmount()
        );
    }

    @Named("normalizeNullable")
    default String normalizeNullable(String value) {
        return value == null || value.isBlank()
                ? null
                : value.trim();
    }

    @Named("trim")
    default String trim(String value) {
        return value.trim();
    }

    @Mapping(target = "id", source = "order.id")
    @Mapping(target = "matchingState", source = "matching.state")
    @Mapping(target = "shipper", source = "matching.shipper")
    AdminOrderSummaryResponse toAdminSummaryResponse(
            Order order,
            OrderMatchingView matching
    );

    @Mapping(target = "id", source = "shipperId")
    AdminOrderSummaryResponse.AssignedShipper toAssignedShipper(ShipperPublicSummary shipper);

    @Mapping(target = "from", source = "order", qualifiedByName = "toFrom")
    @Mapping(target = "to", source = "order", qualifiedByName = "toTo")
    @Mapping(target = "goods", source = "order", qualifiedByName = "toGoods")
    @Mapping(target = "shippingFee", source = "order", qualifiedByName = "toShippingFee")
    @Mapping(target = "timeline", source = "order", qualifiedByName = "toTimeline")
    @Mapping(target = "deliveryFailure", source = "order", qualifiedByName = "toDeliveryFailure")
    @Mapping(target = "cancellation", source = "order", qualifiedByName = "toCancellation")
    @Mapping(target = "matching", source = "matching")
    AdminOrderDetailResponse toAdminDetailResponse(
            Order order,
            OrderMatchingView matching
    );

    CustomerOrderMatchingResponse toCustomerMatching(OrderMatchingView matching);

    AdminOrderMatchingResponse toAdminMatching(OrderMatchingView matching);

    @Named("toFrom")
    @Mapping(target = "name", source = "senderName")
    @Mapping(target = "phone", source = "senderPhone")
    @Mapping(target = "address", source = "pickupAddress")
    @Mapping(target = "latitude", source = "pickupLatitude")
    @Mapping(target = "longitude", source = "pickupLongitude")
    OrderAddressResponse toFrom(Order order);

    @Named("toTo")
    @Mapping(target = "name", source = "receiverName")
    @Mapping(target = "phone", source = "receiverPhone")
    @Mapping(target = "address", source = "deliveryAddress")
    @Mapping(target = "latitude", source = "deliveryLatitude")
    @Mapping(target = "longitude", source = "deliveryLongitude")
    OrderAddressResponse toTo(Order order);

    @Named("toGoods")
    @Mapping(target = "type", source = "goodsType")
    @Mapping(target = "weightTier", source = "goodsWeightTier")
    @Mapping(target = "declaredValue", source = "declaredGoodsValue")
    @Mapping(target = "description", source = "goodsDescription")
    OrderGoodsResponse toGoods(Order order);

    @Named("toShippingFee")
    @Mapping(target = "payer", source = "shippingFeePayer")
    @Mapping(target = "paymentMethod", source = "shippingFeePaymentMethod")
    @Mapping(target = "gross", source = "grossShippingFee")
    @Mapping(target = "discount", source = "shippingDiscountAmount")
    @Mapping(target = "payable", source = "payableShippingFee")
    @Mapping(target = "returnFee", source = "returnFeeAmount")
    OrderShippingFeeResponse toShippingFee(Order order);

    @Named("toTimeline")
    OrderTimelineResponse toTimeline(Order order);

    @Named("toDeliveryFailure")
    default OrderDeliveryFailureResponse toDeliveryFailure(Order order) {
        if (order.getDeliveryFailureReason() == null) {
            return null;
        }

        return new OrderDeliveryFailureResponse(
                order.getDeliveryFailureReason(),
                order.getDeliveryFailureNote(),
                order.getReturnStartedAt(),
                order.getReturnedAt()
        );
    }

    @Named("toCancellation")
    default OrderCancellationResponse toCancellation(Order order) {
        if (order.getCancelledAt() == null) {
            return null;
        }

        return new OrderCancellationResponse(
                order.getCancelledAt(),
                order.getCancelledBy(),
                order.getCancellationReason()
        );
    }

}
