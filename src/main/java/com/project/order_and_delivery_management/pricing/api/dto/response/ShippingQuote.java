package com.project.order_and_delivery_management.pricing.api.dto.response;

public record ShippingQuote(
        Long rateCardId,
        String rateCardCode,
        long rateCardVersion,
        String currency,
        long baseFee,
        long distanceFee,
        long goodsSurcharge,
        long weightSurcharge,
        long grossShippingFee
) {
}