package com.project.delivery.pricing.api.dto.response;

import com.project.delivery.core.constant.ShippingFeePayer;

public record ShippingQuote(
        Long rateCardId,
        String rateCardCode,
        long rateCardVersion,
        String currency,
        long baseFee,
        long distanceFee,
        long goodsSurcharge,
        long weightSurcharge,
        long grossShippingFee,
        long returnFeeAmount,
        int returnFeeRatePercent,
        ShippingFeePayer returnFeePayer
) {
}
