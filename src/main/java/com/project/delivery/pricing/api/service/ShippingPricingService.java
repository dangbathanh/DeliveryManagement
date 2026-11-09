package com.project.delivery.pricing.api.service;

import com.project.delivery.pricing.api.dto.request.ShippingPricingRequest;
import com.project.delivery.pricing.api.dto.response.ShippingQuote;

public interface ShippingPricingService {

    ShippingQuote calculate(ShippingPricingRequest request);
}