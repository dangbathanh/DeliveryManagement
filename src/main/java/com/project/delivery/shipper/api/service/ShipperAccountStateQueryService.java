package com.project.delivery.shipper.api.service;

public interface ShipperAccountStateQueryService {

    boolean isActive(Long shipperId);
}