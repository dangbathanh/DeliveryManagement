package com.project.order_and_delivery_management.notification.api.service;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.constant.NotificationCategory;
import com.project.order_and_delivery_management.notification.api.dto.response.NotificationHistoryResponse;

import java.util.List;

public interface NotificationHistoryService {

    List<NotificationHistoryResponse>
    getRecentNotifications(
            AuthDomain authDomain,
            Long subjectId,
            NotificationCategory category
    );
}