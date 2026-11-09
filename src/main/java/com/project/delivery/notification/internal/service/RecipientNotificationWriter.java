package com.project.delivery.notification.internal.service;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.notification.internal.entity.RecipientNotification;
import com.project.delivery.notification.internal.model.PushNotificationCommand;
import com.project.delivery.notification.internal.repository.RecipientNotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class RecipientNotificationWriter {

    private final RecipientNotificationRepository
            notificationRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Long create(
            AccountType accountType,
            Long subjectId,
            PushNotificationCommand command,
            Instant occurredAt
    ) {
        RecipientNotification notification =
                RecipientNotification.create(
                        accountType,
                        subjectId,
                        command.category(),
                        command.type(),
                        command.title(),
                        command.body(),
                        command.data(),
                        occurredAt
                );

        return notificationRepository
                .save(notification)
                .getId();
    }
}