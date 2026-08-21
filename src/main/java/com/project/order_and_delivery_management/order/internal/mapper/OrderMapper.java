package com.project.order_and_delivery_management.order.internal.mapper;

import com.project.order_and_delivery_management.core.constant.RouteScope;
import com.project.order_and_delivery_management.order.api.dto.request.CreateCustomerOrderRequest;
import com.project.order_and_delivery_management.order.api.dto.response.*;
import com.project.order_and_delivery_management.order.internal.entity.Order;
import com.project.order_and_delivery_management.routing.api.dto.RouteCalculationResult;
import com.project.order_and_delivery_management.user.api.dto.response.CustomerOrderCreationContext;
import com.project.order_and_delivery_management.pricing.api.dto.response.ShippingQuote;
import com.project.order_and_delivery_management.core.constant.OrderPaymentMethod;
import com.project.order_and_delivery_management.core.constant.OrderStatus;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface OrderMapper {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "orderCode", source = "orderCode")
    @Mapping(target = "customerId", source = "context.customerId")
    @Mapping(
            target = "status",
            expression = "java(resolveInitialStatus(request.paymentMethod()))"
    )
    @Mapping(target = "vehicleType", constant = "MOTORBIKE")
    @Mapping(target = "goodsType", source = "request.goodsType")
    @Mapping(target = "goodsWeightTier", source = "request.goodsWeightTier")
    @Mapping(target = "packageQuantity", expression = "java(resolvePackageQuantity(request.packageQuantity()))")
    @Mapping(target = "goodsDescription", expression = "java(normalizeNullable(request.goodsDescription()))")
    @Mapping(target = "notes", expression = "java(normalizeNullable(request.notes()))")
    @Mapping(target = "senderName", source = "context.senderName")
    @Mapping(target = "senderPhone", source = "context.senderPhone")
    @Mapping(target = "pickupDetailAddress", source = "context.pickupDetailAddress")
    @Mapping(target = "pickupMapAddress", source = "context.pickupMapAddress")
    @Mapping(target = "pickupLatitude", source = "context.pickupLatitude")
    @Mapping(target = "pickupLongitude", source = "context.pickupLongitude")
    @Mapping(target = "receiverName", expression = "java(request.receiverName().trim())")
    @Mapping(target = "receiverPhone", expression = "java(request.receiverPhone().trim())")
    @Mapping(target = "deliveryDetailAddress", expression = "java(request.deliveryDetailAddress().trim())")
    @Mapping(target = "deliveryMapAddress", expression = "java(request.deliveryMapAddress().trim())")
    @Mapping(target = "deliveryLatitude", source = "request.deliveryLatitude")
    @Mapping(target = "deliveryLongitude", source = "request.deliveryLongitude")
    @Mapping(target = "distanceMeters", source = "route.distanceMeters")
    @Mapping(target = "routeDurationSeconds", source = "route.durationSeconds")
    @Mapping(
            target = "pickupProvinceCode",
            source = "context.pickupProvinceCode"
    )
    @Mapping(
            target = "deliveryProvinceCode",
            expression = "java(request.deliveryProvinceCode().trim())"
    )
    @Mapping(target = "pricingRateCardId", source = "quote.rateCardId")
    @Mapping(target = "pricingRateCardCode", source = "quote.rateCardCode")
    @Mapping(target = "pricingRateCardVersion", source = "quote.rateCardVersion")
    @Mapping(target = "pricingCurrency", source = "quote.currency")
    @Mapping(target = "pricingBaseFee", source = "quote.baseFee")
    @Mapping(target = "pricingDistanceFee", source = "quote.distanceFee")
    @Mapping(target = "pricingGoodsSurcharge", source = "quote.goodsSurcharge")
    @Mapping(target = "pricingWeightSurcharge", source = "quote.weightSurcharge")
    @Mapping(target = "grossShippingFee", source = "quote.grossShippingFee")
    @Mapping(
            target = "shippingDiscountAmount",
            constant = "0L"
    )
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
            target = "paymentMethod",
            source = "request.paymentMethod"
    )
    @Mapping(
            target = "receiverCustomerId",
            source = "receiverCustomerId"
    )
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
            target = "totalPayableAmount",
            expression = "java(resolveTotalPayableAmount(order))"
    )
    OrderResponse toResponse(Order order);

    @Mapping(
            target = "totalPayableAmount",
            expression = "java(resolveTotalPayableAmount(order))"
    )
    CustomerOrderSummaryResponse toSummaryResponse(Order order);

    List<CustomerOrderSummaryResponse> toSummaryResponses(
            List<Order> orders
    );

    @Mapping(
            target = "routeScope",
            expression = "java(resolveRouteScope(order))"
    )
    @Mapping(
            target = "totalPayableAmount",
            expression = "java(resolveTotalPayableAmount(order))"
    )
    ReceiverOrderResponse toReceiverResponse(Order order);

    @Mapping(
            target = "totalPayableAmount",
            expression = "java(resolveTotalPayableAmount(order))"
    )
    ReceiverOrderSummaryResponse toReceiverSummaryResponse(
            Order order
    );

    List<ReceiverOrderSummaryResponse> toReceiverSummaryResponses(
            List<Order> orders
    );

    @Mapping(target = "orderId", source = "id")
    @Mapping(target = "ownerCustomerId", source = "customerId")
    @Mapping(
            target = "goodsAmount",
            source = "goodsCollectionAmount"
    )
    @Mapping(
            target = "shippingAmount",
            source = "payableShippingFee"
    )
    @Mapping(
            target = "totalAmount",
            expression = "java(resolveTotalPayableAmount(order))"
    )
    @Mapping(target = "currency", source = "pricingCurrency")
    OnlinePaymentOrderSnapshot toOnlinePaymentSnapshot(Order order);


    default RouteScope resolveRouteScope(Order order) {
        return RouteScope.fromProvinceCodes(
                order.getPickupProvinceCode(),
                order.getDeliveryProvinceCode()
        );
    }

    default Long resolveTotalPayableAmount(Order order) {
        if (order.getGoodsCollectionAmount() == null
                || order.getPayableShippingFee() == null) {
            return null;
        }

        return Math.addExact(
                order.getGoodsCollectionAmount(),
                order.getPayableShippingFee()
        );
    }

    default OrderStatus resolveInitialStatus(
            OrderPaymentMethod paymentMethod
    ) {
        if (paymentMethod == null) {
            throw new IllegalArgumentException(
                    "Order payment method is required"
            );
        }

        return paymentMethod == OrderPaymentMethod.ONLINE
                ? OrderStatus.PENDING_PAYMENT
                : OrderStatus.CREATED;
    }

    default int resolvePackageQuantity(Integer quantity) {
        return quantity == null ? 1 : quantity;
    }

    default String normalizeNullable(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
