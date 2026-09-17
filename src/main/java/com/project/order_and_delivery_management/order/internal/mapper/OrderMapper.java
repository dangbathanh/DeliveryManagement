package com.project.order_and_delivery_management.order.internal.mapper;

import com.project.order_and_delivery_management.assignment.api.dto.response.OrderMatchingView;
import com.project.order_and_delivery_management.core.constant.OrderOutcomeType;
import com.project.order_and_delivery_management.core.constant.OrderStatus;
import com.project.order_and_delivery_management.core.constant.OrderVerificationStatus;
import com.project.order_and_delivery_management.core.constant.RouteScope;
import com.project.order_and_delivery_management.order.api.dto.request.CreateCustomerOrderRequest;
import com.project.order_and_delivery_management.order.api.dto.response.*;
import com.project.order_and_delivery_management.order.internal.entity.Order;
import com.project.order_and_delivery_management.pricing.api.dto.response.ShippingQuote;
import com.project.order_and_delivery_management.routing.api.dto.RouteCalculationResult;
import com.project.order_and_delivery_management.user.api.dto.response.CustomerOrderCreationContext;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface OrderMapper {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "orderCode", source = "orderCode")
    @Mapping(target = "customerId", source = "context.customerId")
    @Mapping(target = "status", constant = "CREATED")
    @Mapping(target = "vehicleType", constant = "MOTORBIKE")
    @Mapping(target = "goodsType", source = "request.goodsType")
    @Mapping(target = "goodsWeightTier", source = "request.goodsWeightTier")
    @Mapping(
            target = "packageQuantity",
            expression = "java(resolvePackageQuantity(request.packageQuantity()))"
    )
    @Mapping(
            target = "goodsDescription",
            expression = "java(normalizeNullable(request.goodsDescription()))"
    )
    @Mapping(
            target = "notes",
            expression = "java(normalizeNullable(request.notes()))"
    )
    @Mapping(target = "senderName", source = "context.senderName")
    @Mapping(target = "senderPhone", source = "context.senderPhone")
    @Mapping(
            target = "pickupDetailAddress",
            source = "context.pickupDetailAddress"
    )
    @Mapping(
            target = "pickupMapAddress",
            source = "context.pickupMapAddress"
    )
    @Mapping(
            target = "pickupLatitude",
            source = "context.pickupLatitude"
    )
    @Mapping(
            target = "pickupLongitude",
            source = "context.pickupLongitude"
    )
    @Mapping(
            target = "receiverName",
            expression = "java(request.receiverName().trim())"
    )
    @Mapping(
            target = "receiverPhone",
            expression = "java(request.receiverPhone().trim())"
    )
    @Mapping(
            target = "deliveryDetailAddress",
            expression = "java(request.deliveryDetailAddress().trim())"
    )
    @Mapping(
            target = "deliveryMapAddress",
            expression = "java(request.deliveryMapAddress().trim())"
    )
    @Mapping(
            target = "deliveryLatitude",
            source = "request.deliveryLatitude"
    )
    @Mapping(
            target = "deliveryLongitude",
            source = "request.deliveryLongitude"
    )
    @Mapping(target = "distanceMeters", source = "route.distanceMeters")
    @Mapping(
            target = "routeDurationSeconds",
            source = "route.durationSeconds"
    )
    @Mapping(
            target = "pickupProvinceCode",
            source = "context.pickupProvinceCode"
    )
    @Mapping(
            target = "deliveryProvinceCode",
            expression = "java(request.deliveryProvinceCode().trim())"
    )
    @Mapping(
            target = "pricingRateCardId",
            source = "quote.rateCardId"
    )
    @Mapping(
            target = "pricingRateCardCode",
            source = "quote.rateCardCode"
    )
    @Mapping(
            target = "pricingRateCardVersion",
            source = "quote.rateCardVersion"
    )
    @Mapping(target = "pricingCurrency", source = "quote.currency")
    @Mapping(target = "pricingBaseFee", source = "quote.baseFee")
    @Mapping(
            target = "pricingDistanceFee",
            source = "quote.distanceFee"
    )
    @Mapping(
            target = "pricingGoodsSurcharge",
            source = "quote.goodsSurcharge"
    )
    @Mapping(
            target = "pricingWeightSurcharge",
            source = "quote.weightSurcharge"
    )
    @Mapping(
            target = "grossShippingFee",
            source = "quote.grossShippingFee"
    )
    @Mapping(target = "shippingDiscountAmount", constant = "0L")
    @Mapping(
            target = "payableShippingFee",
            source = "quote.grossShippingFee"
    )
    @Mapping(
            target = "declaredGoodsValue",
            source = "request.declaredGoodsValue"
    )
    @Mapping(
            target = "goodsCollectionAmount",
            source = "request.goodsCollectionAmount"
    )
    @Mapping(
            target = "shippingFeePayer",
            source = "request.shippingFeePayer"
    )
    @Mapping(
            target = "shippingFeePaymentMethod",
            source = "request.shippingFeePaymentMethod"
    )
    @Mapping(
            target = "receiverCustomerId",
            source = "receiverCustomerId"
    )
    @Mapping(target = "returnFeeAmount", source = "quote.returnFeeAmount")
    @Mapping(target = "returnFeeRatePercent", source = "quote.returnFeeRatePercent")
    @Mapping(target = "returnFeePayer", source = "quote.returnFeePayer")
    Order toEntity(
            String orderCode,
            CreateCustomerOrderRequest request,
            CustomerOrderCreationContext context,
            RouteCalculationResult route,
            ShippingQuote quote,
            Long receiverCustomerId
    );

    @Mapping(
            target = "routeScope",
            expression = "java(resolveRouteScope(order))"
    )
    @Mapping(
            target = "expectedCashFlow",
            expression = "java(toExpectedCashFlowResponse(order))"
    )
    @Mapping(target = "matching", source = "matching")
    @Mapping(
            target = "outcomeVerification",
            expression = "java(toOutcomeVerificationResponse(order))"
    )
    OrderResponse toResponse(
            Order order,
            OrderMatchingView matching
    );

    default OrderResponse toResponse(Order order) {
        return toResponse(order, null);
    }

    @Mapping(
            target = "expectedCashFlow",
            expression = "java(toExpectedCashFlowResponse(order))"
    )
    @Mapping(target = "matching", source = "matching")
    CustomerOrderSummaryResponse toSummaryResponse(
            Order order,
            OrderMatchingView matching
    );

    @Mapping(
            target = "routeScope",
            expression = "java(resolveRouteScope(order))"
    )
    @Mapping(
            target = "expectedCashFlow",
            expression = "java(toExpectedCashFlowResponse(order))"
    )
    @Mapping(target = "matching", source = "matching")
    @Mapping(
            target = "outcomeVerification",
            expression = "java(toOutcomeVerificationResponse(order))"
    )
    ReceiverOrderResponse toReceiverResponse(
            Order order,
            OrderMatchingView matching
    );

    default ReceiverOrderResponse toReceiverResponse(Order order) {
        return toReceiverResponse(order, null);
    }

    @Mapping(
            target = "expectedCashFlow",
            expression = "java(toExpectedCashFlowResponse(order))"
    )
    @Mapping(target = "matching", source = "matching")
    ReceiverOrderSummaryResponse toReceiverSummaryResponse(
            Order order,
            OrderMatchingView matching
    );

    @Mapping(target = "orderId", source = "id")
    @Mapping(target = "currency", source = "pricingCurrency")
    AssignmentOrderStateSnapshot toAssignmentOrderStateSnapshot(Order order);

    @Mapping(target = "orderId", source = "id")
    @Mapping(
            target = "routeScope",
            expression = "java(resolveRouteScope(order))"
    )
    @Mapping(
            target = "expectedCashFlow",
            expression = "java(toExpectedCashFlowResponse(order))"
    )
    @Mapping(target = "currency", source = "pricingCurrency")
    OfferOrderPreview toOfferOrderPreview(Order order);

    @Mapping(target = "orderId", source = "id")
    @Mapping(
            target = "routeScope",
            expression = "java(resolveRouteScope(order))"
    )
    @Mapping(
            target = "expectedCashFlow",
            expression = "java(toExpectedCashFlowResponse(order))"
    )
    @Mapping(target = "currency", source = "pricingCurrency")
    AssignedOrderSnapshot toAssignedOrderSnapshot(Order order);

    @Mapping(target = "orderId", source = "id")
    @Mapping(target = "payerCustomerId", source = "customerId")
    @Mapping(
            target = "shippingFeeAmount",
            source = "payableShippingFee"
    )
    @Mapping(target = "currency", source = "pricingCurrency")
    OnlinePaymentOrderSnapshot toOnlinePaymentSnapshot(Order order);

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

    default RouteScope resolveRouteScope(Order order) {
        return RouteScope.fromProvinceCodes(
                order.getPickupProvinceCode(),
                order.getDeliveryProvinceCode()
        );
    }

    default int resolvePackageQuantity(Integer quantity) {
        return quantity == null ? 1 : quantity;
    }

    default String normalizeNullable(String value) {
        return value == null || value.isBlank()
                ? null
                : value.trim();
    }

    default OrderOutcomeVerificationResponse
    toOutcomeVerificationResponse(Order order) {
        if (order.getStatus() == OrderStatus.DELIVERED) {
            return new OrderOutcomeVerificationResponse(
                    order.getId(),
                    order.getStatus(),
                    OrderOutcomeType.DELIVERY,
                    order.getDeliveryVerifiedAt() == null
                            ? OrderVerificationStatus.PENDING
                            : OrderVerificationStatus.VERIFIED,
                    order.getDeliveryVerifiedAt()
            );
        }

        if (order.getStatus() == OrderStatus.RETURNED) {
            return new OrderOutcomeVerificationResponse(
                    order.getId(),
                    order.getStatus(),
                    OrderOutcomeType.RETURN,
                    order.getReturnVerifiedAt() == null
                            ? OrderVerificationStatus.PENDING
                            : OrderVerificationStatus.VERIFIED,
                    order.getReturnVerifiedAt()
            );
        }

        return null;
    }

    @Mapping(
            target = "outcomeVerification",
            expression = "java(toOutcomeVerificationResponse(order))"
    )
    @Mapping(target = "matching", source = "matching")
    AdminOrderSummaryResponse toAdminSummaryResponse(
            Order order,
            OrderMatchingView matching
    );

    @Mapping(
            target = "routeScope",
            expression = "java(resolveRouteScope(order))"
    )
    @Mapping(
            target = "expectedCashFlow",
            expression = "java(toExpectedCashFlowResponse(order))"
    )
    @Mapping(
            target = "outcomeVerification",
            expression = "java(toOutcomeVerificationResponse(order))"
    )
    @Mapping(target = "matching", source = "matching")
    AdminOrderDetailResponse toAdminDetailResponse(
            Order order,
            OrderMatchingView matching
    );

}
