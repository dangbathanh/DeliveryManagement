package com.project.delivery.routing.api.service;

import com.project.delivery.routing.api.dto.RouteCalculationResult;
import com.project.delivery.routing.api.dto.request.RouteCalculationRequest;

public interface RouteCalculationService {

    RouteCalculationResult calculate(RouteCalculationRequest request);
}