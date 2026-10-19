package com.project.order_and_delivery_management.user.internal.repository;

import com.project.order_and_delivery_management.core.constant.ShipperOnlineStatus;

public interface ShipperOnlineStatusCountProjection {

    ShipperOnlineStatus getOnlineStatus();

    long getTotal();
}
