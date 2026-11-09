package com.project.delivery.shipper.api.service;

import com.project.delivery.shipper.api.model.ShipperRegistrationStatus;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.shipper.api.dto.request.RejectShipperRegistrationRequest;
import com.project.delivery.shipper.api.dto.response.ShipperRegistrationDetailResponse;
import com.project.delivery.shipper.api.dto.response.ShipperRegistrationReviewResponse;
import com.project.delivery.shipper.api.dto.response.ShipperRegistrationSummaryResponse;

public interface ShipperRegistrationReviewService {

    PagedData<ShipperRegistrationSummaryResponse> getRegistrations(
            ShipperRegistrationStatus status,
            int page,
            int size
    );
    ShipperRegistrationDetailResponse getRegistrationDetail(
            Long registrationId
    );
    ShipperRegistrationReviewResponse approve(
            Long registrationId,
            Long adminId
    );
    ShipperRegistrationReviewResponse reject(
            Long registrationId,
            Long adminId,
            RejectShipperRegistrationRequest request
    );
}