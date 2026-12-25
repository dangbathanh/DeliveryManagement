package com.project.delivery.assignment.internal.service.impl;

import com.project.delivery.assignment.api.dto.response.ExpectedCashResponse;
import com.project.delivery.assignment.api.dto.response.ShipperOfferResponse;
import com.project.delivery.assignment.internal.entity.DeliveryOffer;
import com.project.delivery.assignment.internal.mapper.DeliveryOfferMapper;
import com.project.delivery.assignment.internal.repository.DeliveryOfferRepository;
import com.project.delivery.commission.api.service.AssignmentCommissionService;
import com.project.delivery.core.constant.DeliveryOfferStatus;
import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;
import com.project.delivery.order.api.dto.response.ExpectedOrderCashFlowResponse;
import com.project.delivery.order.api.dto.response.OfferOrderSnapshot;
import com.project.delivery.order.api.service.OrderAssignmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShipperOfferServiceImplTest {

    private static final Long OFFER_ID = 1L;
    private static final Long ORDER_ID = 2L;
    private static final Long MATCHING_ID = 3L;
    private static final Long SHIPPER_ID = 4L;

    @Mock
    private DeliveryOfferRepository offerRepository;

    @Mock
    private OrderAssignmentService orderService;

    @Mock
    private AssignmentCommissionService commissionService;

    private ShipperOfferServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ShipperOfferServiceImpl(
                offerRepository,
                orderService,
                null,
                null,
                commissionService,
                Mappers.getMapper(DeliveryOfferMapper.class)
        );
    }

    @Test
    void getOffers_returnsRouteGoodsAndExpectedMoney() {
        Instant offeredAt = Instant.now();
        DeliveryOffer offer = DeliveryOffer.create(
                MATCHING_ID, ORDER_ID, SHIPPER_ID, 850, offeredAt, offeredAt, offeredAt.plusSeconds(23));
        offer.setId(OFFER_ID);
        givenPendingOffers(List.of(offer));
        when(orderService.getOfferOrders(Set.of(ORDER_ID))).thenReturn(Map.of(ORDER_ID, order()));
        when(commissionService.calculateCommission(35_000L)).thenReturn(7_000L);

        ShipperOfferResponse expected = new ShipperOfferResponse(
                OFFER_ID,
                "GHX261225ABCDEF1",
                offeredAt,
                offeredAt.plusSeconds(20),
                850,
                5_200,
                new ShipperOfferResponse.OfferLocation("Pickup", BigDecimal.ONE, BigDecimal.TWO),
                new ShipperOfferResponse.OfferLocation("Delivery", BigDecimal.TEN, BigDecimal.ZERO),
                new ShipperOfferResponse.OfferGoods(GoodsType.FRAGILE, GoodsWeightTier.UP_TO_2_KG, "Glass"),
                30_000L,
                28_000,
                new ExpectedCashResponse(300_000L, 0L, 330_000L)
        );

        assertEquals(List.of(expected), service.getOffers(SHIPPER_ID));
    }

    @Test
    void getOffers_withoutPendingOffer_doesNotReadOrders() {
        givenPendingOffers(List.of());

        assertTrue(service.getOffers(SHIPPER_ID).isEmpty());
        verifyNoInteractions(orderService, commissionService);
    }

    private void givenPendingOffers(List<DeliveryOffer> offers) {
        when(offerRepository.findByShipperIdAndStatusAndExpiresAtAfterOrderByExpiresAtAscIdAsc(
                eq(SHIPPER_ID), eq(DeliveryOfferStatus.PENDING), any(Instant.class)))
                .thenReturn(offers);
    }

    private OfferOrderSnapshot order() {
        return new OfferOrderSnapshot(
                ORDER_ID,
                "GHX261225ABCDEF1",
                "Pickup",
                BigDecimal.ONE,
                BigDecimal.TWO,
                "Delivery",
                BigDecimal.TEN,
                BigDecimal.ZERO,
                5_200,
                GoodsType.FRAGILE,
                GoodsWeightTier.UP_TO_2_KG,
                "Glass",
                35_000L,
                30_000L,
                new ExpectedOrderCashFlowResponse(300_000L, 0L, 330_000L, 35_000L, 5_000L)
        );
    }
}
