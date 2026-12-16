package com.project.delivery.order.internal.mapper;

import com.project.delivery.assignment.api.dto.response.OrderMatchingView;
import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.order.api.dto.request.CreateCustomerOrderRequest;
import com.project.delivery.order.api.dto.response.*;
import com.project.delivery.order.internal.entity.Order;
import com.project.delivery.pricing.api.dto.response.ShippingQuote;
import com.project.delivery.routing.api.dto.RouteCalculationResult;
import com.project.delivery.voucher.api.dto.response.VoucherDiscountEstimate;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface OrderMapper {

    @Mapping(target = "serviceType", source = "serviceType")
    @Mapping(target = "routeDurationSeconds", source = "route.durationSeconds")
    CustomerOrderEstimateResponse toEstimateResponse(
            DeliveryServiceType serviceType,
            RouteCalculationResult route,
            ShippingQuote quote,
            VoucherDiscountEstimate voucher
    );

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "orderCode", source = "orderCode")
    @Mapping(target = "customerId", source = "customerId")
    @Mapping(target = "idempotencyKey", source = "idempotencyKey")
    @Mapping(target = "requestHash", source = "requestHash")
    @Mapping(target = "status", constant = "CREATED")
    @Mapping(target = "serviceType", source = "request.serviceType")
    @Mapping(target = "goodsType", source = "request.goodsType")
    @Mapping(target = "goodsWeightTier", source = "request.goodsWeightTier")
    @Mapping(target = "packageQuantity", source = "request.packageQuantity", qualifiedByName = "resolvePackageQuantity")
    @Mapping(target = "goodsDescription", source = "request.goodsDescription", qualifiedByName = "normalizeNullable")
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

    @Mapping(target = "pricingCurrency", constant = BaseConstant.VND_CURRENCY)
    @Mapping(target = "returnFeePayer", constant = "SENDER")
    @Mapping(target = "expectedCashFlow", source = "order", qualifiedByName = "toExpectedCashFlowResponse")
    @Mapping(target = "matching", source = "matching")
    OrderResponse toResponse(
            Order order,
            OrderMatchingView matching
    );

    default OrderResponse toResponse(Order order) {
        return toResponse(order, null);
    }

    @Mapping(target = "expectedCashFlow", source = "order", qualifiedByName = "toExpectedCashFlowResponse")
    @Mapping(target = "matching", source = "matching")
    CustomerOrderSummaryResponse toSummaryResponse(
            Order order,
            OrderMatchingView matching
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

    @Named("resolvePackageQuantity")
    default int resolvePackageQuantity(Integer quantity) {
        return quantity == null ? 1 : quantity;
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

    @Mapping(target = "pricingCurrency", constant = BaseConstant.VND_CURRENCY)
    @Mapping(target = "matching", source = "matching")
    AdminOrderSummaryResponse toAdminSummaryResponse(
            Order order,
            OrderMatchingView matching
    );

    @Mapping(target = "pricingCurrency", constant = BaseConstant.VND_CURRENCY)
    @Mapping(target = "returnFeePayer", constant = "SENDER")
    @Mapping(target = "expectedCashFlow", source = "order", qualifiedByName = "toExpectedCashFlowResponse")
    @Mapping(target = "matching", source = "matching")
    AdminOrderDetailResponse toAdminDetailResponse(
            Order order,
            OrderMatchingView matching
    );

}
