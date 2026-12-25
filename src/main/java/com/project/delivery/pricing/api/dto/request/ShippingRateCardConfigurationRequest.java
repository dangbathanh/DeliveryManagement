package com.project.delivery.pricing.api.dto.request;

import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;

import java.util.List;
import java.util.Map;

public interface ShippingRateCardConfigurationRequest {

    Long baseDistanceMeters();

    Long baseFee();

    List<DistanceTierRequest> distanceTiers();

    Map<GoodsType, Long> goodsSurcharges();

    Map<GoodsWeightTier, Long> weightSurcharges();
}
