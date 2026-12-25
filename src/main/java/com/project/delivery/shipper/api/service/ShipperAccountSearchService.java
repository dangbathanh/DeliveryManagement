package com.project.delivery.shipper.api.service;

import com.project.delivery.core.model.PagedData;
import com.project.delivery.shipper.api.dto.response.ShipperAccountSummaryResponse;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.api.model.ShipperOnlineStatus;

public interface ShipperAccountSearchService {

    PagedData<ShipperAccountSummaryResponse> search(
            String keyword,
            ShipperAccessStatus status,
            ShipperOnboardingStatus onboardingStatus,
            ShipperOnlineStatus onlineStatus,
            int page,
            int size
    );
}
