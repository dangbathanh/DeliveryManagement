package com.project.delivery.assignment.api.service;

import com.project.delivery.assignment.api.dto.response.ShipperAssignmentResponse;
import com.project.delivery.assignment.api.dto.response.ShipperOfferResponse;
import com.project.delivery.core.model.PagedData;

public interface ShipperOfferService {

    PagedData<ShipperOfferResponse> getOffers(
            Long shipperId,
            int page,
            int size
    );

    ShipperOfferResponse getOffer(
            Long shipperId,
            Long offerId
    );

    ShipperAssignmentResponse acceptOffer(
            Long shipperId,
            Long offerId
    );

    void rejectOffer(
            Long shipperId,
            Long offerId
    );

}