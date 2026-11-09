package com.project.delivery.order.api.service;

import com.project.delivery.order.api.dto.response.DeliveryTrackingOrderContext;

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