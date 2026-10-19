package com.project.order_and_delivery_management.notification.internal.service;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.notification.internal.model.PushNotificationCommand;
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
            AuthDomain authDomain,
            Long subjectId,
            PushNotificationCommand command,
            Instant occurredAt
    ) {
        notificationWriter.create(
                authDomain,
                subjectId,
                command,
                occurredAt
        );

        pushSender.send(
                authDomain,
                subjectId,
                command
        );
    }
}