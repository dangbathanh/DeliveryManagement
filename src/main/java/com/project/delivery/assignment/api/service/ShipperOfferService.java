package com.project.delivery.assignment.api.service;

import com.project.delivery.assignment.api.dto.response.ShipperAssignmentResponse;
import com.project.delivery.assignment.api.dto.response.ShipperOfferResponse;

import java.util.List;

public interface ShipperOfferService {

    List<ShipperOfferResponse> getOffers(Long shipperId);

    ShipperAssignmentResponse acceptOffer(
            Long shipperId,
            Long offerId
    );

    void rejectOffer(
            Long shipperId,
            Long offerId
    );

}
