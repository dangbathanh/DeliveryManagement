package com.project.delivery.shipper.internal.repository;

public interface ShipperPublicSummaryProjection {

    Long getShipperId();

    String getFullName();

    String getVehicleType();

    String getLicensePlate();

    String getPhoneNumber();

    Long getRatingScoreTotal();

    Integer getRatingCount();
}