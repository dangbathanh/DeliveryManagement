package com.project.order_and_delivery_management.user.api.service;

import java.util.Set;

public interface ShipperStatusQueryService {

    boolean isActiveAndOnline(Long shipperId);

    Set<Long> findActiveAndOnlineShipperIds(
            Set<Long> shipperIds
    );
}