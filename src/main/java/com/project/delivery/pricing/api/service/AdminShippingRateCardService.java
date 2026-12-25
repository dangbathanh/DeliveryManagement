package com.project.delivery.pricing.api.service;

import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.core.constant.ShippingRateCardStatus;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.pricing.api.dto.request.CreateShippingRateCardRequest;
import com.project.delivery.pricing.api.dto.request.UpdateShippingRateCardRequest;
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
            CreateShippingRateCardRequest request
    );

    ShippingRateCardDetailResponse updateRateCard(
            Long rateCardId,
            Long adminId,
            UpdateShippingRateCardRequest request
    );

    ShippingRateCardDetailResponse activateRateCard(
            Long rateCardId,
            Long adminId
    );
}
