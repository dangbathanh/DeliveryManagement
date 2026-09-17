package com.project.order_and_delivery_management.user.internal.repository;

import java.math.BigDecimal;

public interface ShipperPublicSummaryProjection {

    Long getShipperId();

    String getFullName();

    String getVehicleType();

    String getLicensePlate();

    String getPhoneNumber();

    BigDecimal getRating();
}