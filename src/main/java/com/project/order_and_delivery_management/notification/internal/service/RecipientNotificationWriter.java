package com.project.order_and_delivery_management.notification.internal.service;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.notification.internal.entity.RecipientNotification;
import com.project.order_and_delivery_management.notification.internal.model.PushNotificationCommand;
import com.project.order_and_delivery_management.notification.internal.repository.RecipientNotificationRepository;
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
            AuthDomain authDomain,
            Long subjectId,
            PushNotificationCommand command,
            Instant occurredAt
    ) {
        RecipientNotification notification =
                RecipientNotification.create(
                        authDomain,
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