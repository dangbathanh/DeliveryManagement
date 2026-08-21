package com.project.order_and_delivery_management.routing.api.model;

import java.math.BigDecimal;

public record RoutePoint(
        BigDecimal latitude,
        BigDecimal longitude
) {
}