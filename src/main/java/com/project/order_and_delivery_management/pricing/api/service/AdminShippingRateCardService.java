package com.project.order_and_delivery_management.pricing.api.service;

import com.project.order_and_delivery_management.core.constant.ShippingRateCardStatus;
import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.pricing.api.dto.request.SaveShippingRateCardRequest;
import com.project.order_and_delivery_management.pricing.api.dto.response.ShippingRateCardDetailResponse;
import com.project.order_and_delivery_management.pricing.api.dto.response.ShippingRateCardSummaryResponse;

public interface AdminShippingRateCardService {

    PagedData<ShippingRateCardSummaryResponse> getRateCards(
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
