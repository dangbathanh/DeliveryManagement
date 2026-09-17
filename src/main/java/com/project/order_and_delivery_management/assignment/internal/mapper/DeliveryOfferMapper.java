package com.project.order_and_delivery_management.assignment.internal.mapper;

import com.project.order_and_delivery_management.assignment.api.dto.response.ShipperOfferResponse;
import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryOffer;
import com.project.order_and_delivery_management.order.api.dto.response.OfferOrderPreview;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DeliveryOfferMapper {

    @Mapping(
            target = "offerId",
            source = "offer.id"
    )
    @Mapping(
            target = "orderId",
            source = "preview.orderId"
    )
    ShipperOfferResponse toResponse(
            DeliveryOffer offer,
            OfferOrderPreview preview
    );
}