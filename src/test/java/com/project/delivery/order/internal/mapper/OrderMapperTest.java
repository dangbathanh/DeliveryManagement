package com.project.delivery.order.internal.mapper;

import com.project.delivery.assignment.api.dto.response.OrderMatchingView;
import com.project.delivery.core.constant.DeliveryFailureReason;
import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;
import com.project.delivery.core.constant.OrderCancelledBy;
import com.project.delivery.core.constant.OrderMatchingDisplayState;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.core.constant.ShippingFeePayer;
import com.project.delivery.core.constant.ShippingFeePaymentMethod;
import com.project.delivery.order.api.dto.request.CreateCustomerOrderRequest;
import com.project.delivery.order.api.dto.request.OrderAddressRequest;
import com.project.delivery.order.api.dto.request.OrderGoodsRequest;
import com.project.delivery.order.api.dto.request.OrderShippingFeeRequest;
import com.project.delivery.order.api.dto.response.AdminOrderDetailResponse;
import com.project.delivery.order.api.dto.response.AdminOrderSummaryResponse;
import com.project.delivery.order.api.dto.response.CustomerOrderMatchingResponse;
import com.project.delivery.order.api.dto.response.CustomerOrderShipperResponse;
import com.project.delivery.order.api.dto.response.OrderAddressResponse;
import com.project.delivery.order.api.dto.response.OrderCancellationResponse;
import com.project.delivery.order.api.dto.response.OrderDeliveryFailureResponse;
import com.project.delivery.order.api.dto.response.OrderGoodsResponse;
import com.project.delivery.order.api.dto.response.OrderResponse;
import com.project.delivery.order.api.dto.response.OrderShippingFeeResponse;
import com.project.delivery.order.api.dto.response.OrderTimelineResponse;
import com.project.delivery.order.internal.entity.Order;
import com.project.delivery.pricing.api.dto.response.ShippingQuote;
import com.project.delivery.routing.api.dto.RouteCalculationResult;
import com.project.delivery.shipper.api.dto.response.ShipperPublicSummary;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class OrderMapperTest {

    private static final Instant NOW = Instant.parse("2026-12-25T03:00:00Z");

    private final OrderMapper mapper = Mappers.getMapper(OrderMapper.class);

    @Test
    void toEntity_readsNestedRequest() {
        CreateCustomerOrderRequest request = new CreateCustomerOrderRequest(
                DeliveryServiceType.MOTORBIKE,
                new OrderAddressRequest(" An ", "0900000001", "Pickup", BigDecimal.ONE, BigDecimal.TWO),
                new OrderAddressRequest("Binh", "0900000002", "Delivery", BigDecimal.TEN, BigDecimal.ZERO),
                new OrderGoodsRequest(GoodsType.FRAGILE, GoodsWeightTier.UP_TO_2_KG, 500_000L, " Glass "),
                300_000L,
                new OrderShippingFeeRequest(ShippingFeePayer.RECEIVER, ShippingFeePaymentMethod.CASH),
                null,
                " "
        );
        ShippingQuote quote = new ShippingQuote(
                1L, "CARD", 1L, "VND", 35_000L, 0L, 0L, 0L, 35_000L, 17_500L, 50, ShippingFeePayer.SENDER);

        Order order = mapper.toEntity(
                "CODE-1", 1L, "key", "hash", request, new RouteCalculationResult(5_200L, 900L), quote);

        assertEquals("An", order.getSenderName());
        assertEquals("Delivery", order.getDeliveryAddress());
        assertEquals(GoodsType.FRAGILE, order.getGoodsType());
        assertEquals(GoodsWeightTier.UP_TO_2_KG, order.getGoodsWeightTier());
        assertEquals(500_000L, order.getDeclaredGoodsValue());
        assertEquals("Glass", order.getGoodsDescription());
        assertEquals(300_000L, order.getGoodsCollectionAmount());
        assertEquals(ShippingFeePayer.RECEIVER, order.getShippingFeePayer());
        assertEquals(ShippingFeePaymentMethod.CASH, order.getShippingFeePaymentMethod());
        assertNull(order.getNotes());
    }

    @Test
    void toResponse_groupsOrderDataWithoutShipperId() {
        OrderResponse response = mapper.toResponse(order().status(OrderStatus.ASSIGNED).build(), matching());

        assertEquals(
                new OrderAddressResponse("An", "0900000001", "Pickup", BigDecimal.ONE, BigDecimal.TWO),
                response.from());
        assertEquals(
                new OrderAddressResponse("Binh", "0900000002", "Delivery", BigDecimal.TEN, BigDecimal.ZERO),
                response.to());
        assertEquals(
                new OrderGoodsResponse(GoodsType.FRAGILE, GoodsWeightTier.UP_TO_2_KG, 500_000L, "Glass"),
                response.goods());
        assertEquals(
                new OrderShippingFeeResponse(
                        ShippingFeePayer.RECEIVER, ShippingFeePaymentMethod.CASH, 35_000L, 5_000L, 30_000L, 17_500L),
                response.shippingFee());
        assertEquals(
                new CustomerOrderMatchingResponse(
                        OrderMatchingDisplayState.ASSIGNED,
                        new CustomerOrderShipperResponse(
                                "Shipper", "MOTORBIKE", "59A1-12345", "0900000003", BigDecimal.TEN, 3)),
                response.matching());
        assertNull(response.deliveryFailure());
    }

    @Test
    void toResponse_withoutMatching_keepsOrderData() {
        OrderResponse response = mapper.toResponse(order().status(OrderStatus.CREATED).build());

        assertEquals("CODE-1", response.orderCode());
        assertNull(response.matching());
    }

    @Test
    void toAdminDetailResponse_groupsFailureAndTimeline() {
        Order order = order()
                .status(OrderStatus.RETURNING)
                .pickedUpAt(NOW)
                .deliveryStartedAt(NOW.plusSeconds(60))
                .deliveryFailureReason(DeliveryFailureReason.RECEIVER_REFUSED)
                .deliveryFailureNote("Refused")
                .returnStartedAt(NOW.plusSeconds(120))
                .build();

        AdminOrderDetailResponse response = mapper.toAdminDetailResponse(order, matching());

        assertEquals(9L, response.matching().shipper().shipperId());
        assertEquals(new OrderTimelineResponse(NOW, NOW.plusSeconds(60), null), response.timeline());
        assertEquals(
                new OrderDeliveryFailureResponse(
                        DeliveryFailureReason.RECEIVER_REFUSED, "Refused", NOW.plusSeconds(120), null),
                response.deliveryFailure());
        assertNull(response.cancellation());
    }

    @Test
    void toAdminDetailResponse_groupsCancellation() {
        Order order = order()
                .status(OrderStatus.CANCELLED)
                .cancelledAt(NOW)
                .cancelledBy(OrderCancelledBy.ORDER_OWNER)
                .cancellationReason("Changed mind")
                .build();

        AdminOrderDetailResponse response = mapper.toAdminDetailResponse(order, null);

        assertEquals(
                new OrderCancellationResponse(NOW, OrderCancelledBy.ORDER_OWNER, "Changed mind"),
                response.cancellation());
        assertNull(response.deliveryFailure());
    }

    @Test
    void toAdminSummaryResponse_keepsListFields() {
        Order order = order().status(OrderStatus.ASSIGNED).build();
        order.setId(1L);
        order.setCreatedAt(NOW);

        assertEquals(
                new AdminOrderSummaryResponse(
                        1L,
                        "CODE-1",
                        OrderStatus.ASSIGNED,
                        "An",
                        "Binh",
                        30_000L,
                        OrderMatchingDisplayState.ASSIGNED,
                        new AdminOrderSummaryResponse.AssignedShipper(9L, "Shipper"),
                        NOW
                ),
                mapper.toAdminSummaryResponse(order, matching())
        );
    }

    @Test
    void toAdminSummaryResponse_withoutMatching_hasNoShipper() {
        AdminOrderSummaryResponse response =
                mapper.toAdminSummaryResponse(order().status(OrderStatus.CREATED).build(), null);

        assertNull(response.matchingState());
        assertNull(response.shipper());
    }

    private static OrderMatchingView matching() {
        return new OrderMatchingView(
                1L,
                OrderMatchingDisplayState.ASSIGNED,
                2L,
                new ShipperPublicSummary(
                        9L, "Shipper", "MOTORBIKE", "59A1-12345", "0900000003", BigDecimal.TEN, 3)
        );
    }

    private static Order.OrderBuilder order() {
        return Order.builder()
                .orderCode("CODE-1")
                .customerId(1L)
                .serviceType(DeliveryServiceType.MOTORBIKE)
                .goodsType(GoodsType.FRAGILE)
                .goodsWeightTier(GoodsWeightTier.UP_TO_2_KG)
                .declaredGoodsValue(500_000L)
                .goodsDescription("Glass")
                .goodsCollectionAmount(300_000L)
                .shippingFeePayer(ShippingFeePayer.RECEIVER)
                .shippingFeePaymentMethod(ShippingFeePaymentMethod.CASH)
                .senderName("An")
                .senderPhone("0900000001")
                .pickupAddress("Pickup")
                .pickupLatitude(BigDecimal.ONE)
                .pickupLongitude(BigDecimal.TWO)
                .receiverName("Binh")
                .receiverPhone("0900000002")
                .deliveryAddress("Delivery")
                .deliveryLatitude(BigDecimal.TEN)
                .deliveryLongitude(BigDecimal.ZERO)
                .distanceMeters(5_200)
                .grossShippingFee(35_000L)
                .shippingDiscountAmount(5_000L)
                .payableShippingFee(30_000L)
                .returnFeeAmount(17_500L);
    }
}
