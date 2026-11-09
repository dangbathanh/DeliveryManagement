package com.project.delivery.notification.api.service;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.NotificationCategory;
import com.project.delivery.notification.api.dto.response.NotificationHistoryResponse;

import java.util.List;

public interface NotificationHistoryService {

    List<NotificationHistoryResponse>
    getRecentNotifications(
            AccountType accountType,
            Long subjectId,
            NotificationCategory category
    );
}