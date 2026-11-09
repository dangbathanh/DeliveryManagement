package com.project.delivery.notification.api.service;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.notification.api.dto.request.RegisterNotificationDeviceRequest;
import com.project.delivery.notification.api.dto.response.NotificationDeviceResponse;

public interface NotificationDeviceService {

    NotificationDeviceResponse register(
            AccountType accountType,
            Long subjectId,
            RegisterNotificationDeviceRequest request
    );

    void deactivate(
            AccountType accountType,
            Long subjectId,
            Long deviceId
    );
}