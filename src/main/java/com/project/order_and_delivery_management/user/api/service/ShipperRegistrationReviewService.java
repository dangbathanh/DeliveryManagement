package com.project.order_and_delivery_management.user.api.service;

import com.project.order_and_delivery_management.core.constant.ShipperRegistrationStatus;
import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.user.api.dto.request.RejectShipperRegistrationRequest;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperRegistrationDetailResponse;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperRegistrationReviewResponse;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperRegistrationSummaryResponse;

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