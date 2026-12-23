package com.project.delivery.assignment.internal.mapper;

import com.project.delivery.assignment.api.dto.response.ShipperOfferResponse;
import com.project.delivery.assignment.internal.entity.DeliveryOffer;
import com.project.delivery.order.api.dto.response.OfferOrderPreview;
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
    @Mapping(
            target = "expiresAt",
            source = "offer.displayExpiresAt"
    )
    ShipperOfferResponse toResponse(
            DeliveryOffer offer,
            OfferOrderPreview preview
    );
}