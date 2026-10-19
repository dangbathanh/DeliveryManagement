package com.project.order_and_delivery_management.notification.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.NotificationCategory;
import com.project.order_and_delivery_management.notification.api.dto.response.NotificationHistoryResponse;
import com.project.order_and_delivery_management.notification.api.service.NotificationHistoryService;
import com.project.order_and_delivery_management.notification.internal.entity.RecipientNotification;
import com.project.order_and_delivery_management.notification.internal.mapper.RecipientNotificationMapper;
import com.project.order_and_delivery_management.notification.internal.repository.RecipientNotificationRepository;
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
            AuthDomain authDomain,
            Long subjectId,
            NotificationCategory category
    ) {
        requireRecipient(authDomain, subjectId);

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
                        .findByAuthDomainAndSubjectId(
                                authDomain,
                                subjectId,
                                recentLimit
                        )
                        : notificationRepository
                        .findByAuthDomainAndSubjectIdAndCategory(
                                authDomain,
                                subjectId,
                                category,
                                recentLimit
                        );

        return notifications.stream()
                .map(notificationMapper::toResponse)
                .toList();
    }

    private void requireRecipient(
            AuthDomain authDomain,
            Long subjectId
    ) {
        boolean supportedDomain =
                authDomain == AuthDomain.CUSTOMER
                        || authDomain == AuthDomain.SHIPPER;

        if (!supportedDomain
                || subjectId == null
                || subjectId <= 0) {
            throw new IllegalArgumentException(
                    "Notification recipient is invalid"
            );
        }
    }
}