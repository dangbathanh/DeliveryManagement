package com.project.order_and_delivery_management.order.api.service;

import com.project.order_and_delivery_management.order.api.dto.response.DeliveryTrackingOrderContext;

public interface OrderDeliveryTrackingAccessService {

    DeliveryTrackingOrderContext getForAssignment(Long orderId);

    DeliveryTrackingOrderContext requireOwned(
            Long orderId,
            Long customerId
    );

    DeliveryTrackingOrderContext requireReceived(
            Long orderId,
            Long receiverCustomerId
    );
}