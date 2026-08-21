package com.project.order_and_delivery_management.pricing.api.service;

import com.project.order_and_delivery_management.pricing.api.dto.request.ShippingPricingRequest;
import com.project.order_and_delivery_management.pricing.api.dto.response.ShippingQuote;

public interface ShippingPricingService {

    ShippingQuote calculate(ShippingPricingRequest request);
}