package com.project.delivery.assignment.internal.mapper;

import com.project.delivery.assignment.api.dto.response.ExpectedCashResponse;
import com.project.delivery.assignment.api.dto.response.ShipperAssignmentHistorySummaryResponse;
import com.project.delivery.assignment.api.dto.response.ShipperOrderResponse;
import com.project.delivery.assignment.internal.entity.DeliveryAssignment;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.core.constant.DeliveryFailureReason;
import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.core.constant.ShippingFeePayer;
import com.project.delivery.core.constant.ShippingFeePaymentMethod;
import com.project.delivery.order.api.dto.response.AssignedOrderSnapshot;
import com.project.delivery.order.api.dto.response.ExpectedOrderCashFlowResponse;
import com.project.delivery.order.api.dto.response.OfferOrderPreview;
import com.project.delivery.order.api.dto.response.OrderAddressResponse;
import com.project.delivery.order.api.dto.response.OrderDeliveryFailureResponse;
import com.project.delivery.order.api.dto.response.OrderGoodsResponse;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DeliveryAssignmentMapperTest {

    private static final Instant RETURN_STARTED_AT = Instant.parse("2026-12-25T03:00:00Z");
    private static final ExpectedOrderCashFlowResponse CASH_FLOW =
            new ExpectedOrderCashFlowResponse(300_000L, 0L, 330_000L, 35_000L, 5_000L);

    private final DeliveryAssignmentMapper mapper = Mappers.getMapper(DeliveryAssignmentMapper.class);

    @Test
    void toOrderResponse_groupsAssignedOrder() {
        AssignedOrderSnapshot order = new AssignedOrderSnapshot(
                1L,
                "CODE-1",
                OrderStatus.RETURNING,
                GoodsType.FRAGILE,
                GoodsWeightTier.UP_TO_2_KG,
                500_000L,
                300_000L,
                ShippingFeePayer.RECEIVER,
                ShippingFeePaymentMethod.CASH,
                "Glass",
                "Call first",
                "An",
                "0900000001",
                "Pickup",
                BigDecimal.ONE,
                BigDecimal.TWO,
                "Binh",
                "0900000002",
                "Delivery",
                BigDecimal.TEN,
                BigDecimal.ZERO,
                5_200,
                35_000L,
                5_000L,
                30_000L,
                17_500L,
                CASH_FLOW,
                "VND",
                DeliveryFailureReason.RECEIVER_REFUSED,
                "Refused",
                RETURN_STARTED_AT,
                null
        );

        ShipperOrderResponse expected = new ShipperOrderResponse(
                "CODE-1",
                OrderStatus.RETURNING,
                new OrderAddressResponse("An", "0900000001", "Pickup", BigDecimal.ONE, BigDecimal.TWO),
                new OrderAddressResponse("Binh", "0900000002", "Delivery", BigDecimal.TEN, BigDecimal.ZERO),
                new OrderGoodsResponse(GoodsType.FRAGILE, GoodsWeightTier.UP_TO_2_KG, 500_000L, "Glass"),
                5_200,
                300_000L,
                new ShipperOrderResponse.ShipperOrderShippingFee(
                        ShippingFeePayer.RECEIVER, ShippingFeePaymentMethod.CASH, 30_000L),
                new ExpectedCashResponse(300_000L, 0L, 330_000L),
                "Call first",
                new OrderDeliveryFailureResponse(
                        DeliveryFailureReason.RECEIVER_REFUSED, "Refused", RETURN_STARTED_AT, null)
        );

        assertEquals(expected, mapper.toOrderResponse(order));
    }

    @Test
    void toHistorySummary_keepsListFields() {
        DeliveryAssignment assignment = DeliveryAssignment.createManually(1L, 3L, RETURN_STARTED_AT);
        assignment.setId(2L);
        assignment.cancelByShipper(RETURN_STARTED_AT.plusSeconds(60), "Busy");

        assertEquals(
                new ShipperAssignmentHistorySummaryResponse(
                        2L,
                        DeliveryAssignmentStatus.CANCELLED,
                        RETURN_STARTED_AT,
                        RETURN_STARTED_AT.plusSeconds(60),
                        new ShipperAssignmentHistorySummaryResponse.HistoryOrder(
                                "CODE-1", GoodsType.FRAGILE, "Glass", 5_200, 30_000L)
                ),
                mapper.toHistorySummary(assignment, preview())
        );
    }

    @Test
    void toCancelledOrderResponse_hidesContactsAndNotes() {
        ShipperOrderResponse expected = new ShipperOrderResponse(
                "CODE-1",
                null,
                null,
                null,
                new OrderGoodsResponse(GoodsType.FRAGILE, GoodsWeightTier.UP_TO_2_KG, null, "Glass"),
                5_200,
                300_000L,
                new ShipperOrderResponse.ShipperOrderShippingFee(
                        ShippingFeePayer.RECEIVER, ShippingFeePaymentMethod.CASH, 30_000L),
                new ExpectedCashResponse(300_000L, 0L, 330_000L),
                null,
                null
        );

        assertEquals(expected, mapper.toCancelledOrderResponse(preview()));
    }

    private static OfferOrderPreview preview() {
        return new OfferOrderPreview(
                1L,
                "CODE-1",
                GoodsType.FRAGILE,
                GoodsWeightTier.UP_TO_2_KG,
                "Glass",
                5_200,
                ShippingFeePayer.RECEIVER,
                ShippingFeePaymentMethod.CASH,
                35_000L,
                5_000L,
                30_000L,
                17_500L,
                CASH_FLOW,
                "VND"
        );
    }
}
