package com.project.order_and_delivery_management.routing.api.service;

import com.project.order_and_delivery_management.routing.api.dto.RouteCalculationResult;
import com.project.order_and_delivery_management.routing.api.dto.request.RouteCalculationRequest;

public interface RouteCalculationService {

    RouteCalculationResult calculate(RouteCalculationRequest request);
}