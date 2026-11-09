package com.project.delivery.notification.internal.service;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.notification.internal.model.PushNotificationCommand;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class NotificationDispatchService {

    private final RecipientNotificationWriter
            notificationWriter;

    private final FirebasePushNotificationSender
            pushSender;

    public void dispatch(
            AccountType accountType,
            Long subjectId,
            PushNotificationCommand command,
            Instant occurredAt
    ) {
        notificationWriter.create(
                accountType,
                subjectId,
                command,
                occurredAt
        );

        pushSender.send(
                accountType,
                subjectId,
                command
        );
    }
}