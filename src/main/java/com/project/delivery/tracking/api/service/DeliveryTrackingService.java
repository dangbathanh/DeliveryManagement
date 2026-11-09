package com.project.delivery.tracking.api.service;

import com.project.delivery.tracking.api.dto.request.UpdateDeliveryTrackingLocationRequest;
import com.project.delivery.tracking.api.dto.response.DeliveryTrackingLocationResponse;
import com.project.delivery.tracking.api.dto.response.DeliveryTrackingUpdateResponse;

public interface DeliveryTrackingService {

    DeliveryTrackingUpdateResponse update(
            Long shipperId,
            Long assignmentId,
            UpdateDeliveryTrackingLocationRequest request
    );

    DeliveryTrackingLocationResponse getForOwner(
            Long customerId,
            Long orderId
    );

    DeliveryTrackingLocationResponse getForReceiver(
            Long receiverCustomerId,
            Long orderId
    );
}