package com.project.order_and_delivery_management.user.internal.repository;

public interface ShipperPublicSummaryProjection {

    Long getShipperId();

    String getFullName();

    String getVehicleType();

    String getLicensePlate();

    String getPhoneNumber();

    Long getRatingScoreTotal();

    Integer getRatingCount();
}