package com.project.order_and_delivery_management.notification.api.service;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.notification.api.dto.request.RegisterNotificationDeviceRequest;
import com.project.order_and_delivery_management.notification.api.dto.response.NotificationDeviceResponse;

public interface NotificationDeviceService {

    NotificationDeviceResponse register(
            AuthDomain authDomain,
            Long subjectId,
            RegisterNotificationDeviceRequest request
    );

    void deactivate(
            AuthDomain authDomain,
            Long subjectId,
            Long deviceId
    );
}