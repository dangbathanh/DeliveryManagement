package com.project.delivery.assignment.internal.mapper;

import com.project.delivery.assignment.api.dto.response.ExpectedCashResponse;
import com.project.delivery.assignment.api.dto.response.ShipperOfferResponse;
import com.project.delivery.assignment.internal.entity.DeliveryOffer;
import com.project.delivery.order.api.dto.response.ExpectedOrderCashFlowResponse;
import com.project.delivery.order.api.dto.response.OfferOrderSnapshot;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface DeliveryOfferMapper {

    @Mapping(target = "offerId", source = "offer.id")
    @Mapping(target = "expiresAt", source = "offer.displayExpiresAt")
    @Mapping(target = "from", source = "order", qualifiedByName = "toFrom")
    @Mapping(target = "to", source = "order", qualifiedByName = "toTo")
    @Mapping(target = "goods", source = "order", qualifiedByName = "toGoods")
    @Mapping(target = "estimatedNetEarningAmount", source = "estimatedNetEarningAmount")
    @Mapping(target = "expectedCash", source = "order.expectedCashFlow")
    ShipperOfferResponse toResponse(
            DeliveryOffer offer,
            OfferOrderSnapshot order,
            long estimatedNetEarningAmount
    );

    @Named("toFrom")
    default ShipperOfferResponse.OfferLocation toFrom(OfferOrderSnapshot order) {
        return new ShipperOfferResponse.OfferLocation(
                order.pickupAddress(),
                order.pickupLatitude(),
                order.pickupLongitude()
        );
    }

    @Named("toTo")
    default ShipperOfferResponse.OfferLocation toTo(OfferOrderSnapshot order) {
        return new ShipperOfferResponse.OfferLocation(
                order.deliveryAddress(),
                order.deliveryLatitude(),
                order.deliveryLongitude()
        );
    }

    @Named("toGoods")
    default ShipperOfferResponse.OfferGoods toGoods(OfferOrderSnapshot order) {
        return new ShipperOfferResponse.OfferGoods(
                order.goodsType(),
                order.goodsWeightTier(),
                order.goodsDescription()
        );
    }

    @Mapping(target = "advance", source = "expectedAdvanceAmount")
    @Mapping(target = "collectFromSender", source = "expectedSenderCollectionAmount")
    @Mapping(target = "collectFromReceiver", source = "expectedReceiverCollectionAmount")
    ExpectedCashResponse toExpectedCash(ExpectedOrderCashFlowResponse cashFlow);
}
