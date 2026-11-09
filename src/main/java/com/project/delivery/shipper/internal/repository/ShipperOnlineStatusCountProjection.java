package com.project.delivery.shipper.internal.repository;

import com.project.delivery.shipper.api.model.ShipperOnlineStatus;

public interface ShipperOnlineStatusCountProjection {

    ShipperOnlineStatus getOnlineStatus();

    long getTotal();
}
