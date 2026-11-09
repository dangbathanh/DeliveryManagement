package com.project.delivery.notification.internal.service.impl;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.NotificationCategory;
import com.project.delivery.notification.api.dto.response.NotificationHistoryResponse;
import com.project.delivery.notification.api.service.NotificationHistoryService;
import com.project.delivery.notification.internal.entity.RecipientNotification;
import com.project.delivery.notification.internal.mapper.RecipientNotificationMapper;
import com.project.delivery.notification.internal.repository.RecipientNotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationHistoryServiceImpl
        implements NotificationHistoryService {

    private final RecipientNotificationRepository
            notificationRepository;

    private final RecipientNotificationMapper
            notificationMapper;

    @Override
    public List<NotificationHistoryResponse>
    getRecentNotifications(
            AccountType accountType,
            Long subjectId,
            NotificationCategory category
    ) {
        requireRecipient(accountType, subjectId);

        PageRequest recentLimit = PageRequest.of(
                0,
                BaseConstant.NOTIFICATION_RECENT_LIMIT,
                Sort.by(
                        Sort.Order.desc("occurredAt"),
                        Sort.Order.desc("id")
                )
        );

        List<RecipientNotification> notifications =
                category == null
                        ? notificationRepository
                        .findByAccountTypeAndSubjectId(
                                accountType,
                                subjectId,
                                recentLimit
                        )
                        : notificationRepository
                        .findByAccountTypeAndSubjectIdAndCategory(
                                accountType,
                                subjectId,
                                category,
                                recentLimit
                        );

        return notifications.stream()
                .map(notificationMapper::toResponse)
                .toList();
    }

    private void requireRecipient(
            AccountType accountType,
            Long subjectId
    ) {
        boolean supportedDomain =
                accountType == AccountType.CUSTOMER
                        || accountType == AccountType.SHIPPER;

        if (!supportedDomain
                || subjectId == null
                || subjectId <= 0) {
            throw new IllegalArgumentException(
                    "Notification recipient is invalid"
            );
        }
    }
}