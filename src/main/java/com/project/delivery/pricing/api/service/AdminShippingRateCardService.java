package com.project.delivery.pricing.api.service;

import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.core.constant.ShippingRateCardStatus;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.pricing.api.dto.request.SaveShippingRateCardRequest;
import com.project.delivery.pricing.api.dto.response.ShippingRateCardDetailResponse;
import com.project.delivery.pricing.api.dto.response.ShippingRateCardSummaryResponse;

public interface AdminShippingRateCardService {

    PagedData<ShippingRateCardSummaryResponse> getRateCards(
            DeliveryServiceType serviceType,
            ShippingRateCardStatus status,
            int page,
            int size
    );

    ShippingRateCardDetailResponse getRateCard(Long rateCardId);

    ShippingRateCardDetailResponse createRateCard(
            Long adminId,
            SaveShippingRateCardRequest request
    );

    ShippingRateCardDetailResponse updateRateCard(
            Long rateCardId,
            Long adminId,
            SaveShippingRateCardRequest request
    );

    ShippingRateCardDetailResponse activateRateCard(
            Long rateCardId,
            Long adminId
    );
}
