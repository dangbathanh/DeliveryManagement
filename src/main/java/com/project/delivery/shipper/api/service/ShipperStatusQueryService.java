package com.project.delivery.shipper.api.service;

import java.util.Set;

public interface ShipperStatusQueryService {

    boolean isActiveAndOnline(Long shipperId);

    Set<Long> findActiveAndOnlineShipperIds(
            Set<Long> shipperIds
    );
}