package com.project.delivery.notification.internal.service;

import com.google.firebase.messaging.BatchResponse;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.MessagingErrorCode;
import com.google.firebase.messaging.MulticastMessage;
import com.google.firebase.messaging.Notification;
import com.google.firebase.messaging.SendResponse;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.notification.internal.model.PushNotificationCommand;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import com.project.delivery.notification.internal.service.impl.NotificationDeviceServiceImpl;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class FirebasePushNotificationSender {

    private static final int FIREBASE_MULTICAST_LIMIT = 500;

    private final ObjectProvider<FirebaseMessaging>
            firebaseMessagingProvider;

    private final NotificationDeviceServiceImpl
            notificationDeviceService;

    public void send(
            AccountType accountType,
            Long subjectId,
            PushNotificationCommand command
    ) {
        FirebaseMessaging firebaseMessaging =
                firebaseMessagingProvider.getIfAvailable();

        if (firebaseMessaging == null) {
            log.debug(
                    "Firebase notification disabled accountType={} subjectId={}",
                    accountType,
                    subjectId
            );
            return;
        }

        List<String> installationIds =
                notificationDeviceService
                        .findActiveInstallationIds(
                                accountType,
                                subjectId
                        );

        if (installationIds.isEmpty()) {
            return;
        }

        int successCount = 0;
        int failureCount = 0;
        Set<String> invalidInstallationIds =
                new HashSet<>();

        for (int start = 0;
             start < installationIds.size();
             start += FIREBASE_MULTICAST_LIMIT) {
            int end = Math.min(
                    start + FIREBASE_MULTICAST_LIMIT,
                    installationIds.size()
            );

            List<String> batch =
                    installationIds.subList(start, end);

            try {
                BatchResult result = sendBatch(
                        firebaseMessaging,
                        batch,
                        command
                );

                successCount += result.successCount();
                failureCount += result.failureCount();
                invalidInstallationIds.addAll(
                        result.invalidInstallationIds()
                );
            } catch (FirebaseMessagingException exception) {
                failureCount += batch.size();

                log.error(
                        "Firebase push batch failed accountType={} subjectId={} targetCount={}",
                        accountType,
                        subjectId,
                        batch.size(),
                        exception
                );
            }
        }

        notificationDeviceService
                .deactivateInvalidInstallations(
                        invalidInstallationIds
                );

        log.info(
                "Push notification processed accountType={} subjectId={} successCount={} failureCount={}",
                accountType,
                subjectId,
                successCount,
                failureCount
        );
    }

    private BatchResult sendBatch(
            FirebaseMessaging firebaseMessaging,
            List<String> installationIds,
            PushNotificationCommand command
    ) throws FirebaseMessagingException {
        MulticastMessage message =
                MulticastMessage.builder()
                        .setNotification(
                                Notification.builder()
                                        .setTitle(command.title())
                                        .setBody(command.body())
                                        .build()
                        )
                        .putAllData(toFirebaseData(command))
                        .addAllFids(installationIds)
                        .build();

        BatchResponse response =
                firebaseMessaging.sendEachForMulticast(message);

        Set<String> invalidInstallationIds =
                new HashSet<>();

        List<SendResponse> responses =
                response.getResponses();

        for (int index = 0;
             index < responses.size();
             index++) {
            SendResponse sendResponse =
                    responses.get(index);

            FirebaseMessagingException exception =
                    sendResponse.getException();

            if (exception != null
                    && exception.getMessagingErrorCode()
                    == MessagingErrorCode.UNREGISTERED) {
                invalidInstallationIds.add(
                        installationIds.get(index)
                );
            }
        }

        return new BatchResult(
                response.getSuccessCount(),
                response.getFailureCount(),
                invalidInstallationIds
        );
    }

    private Map<String, String> toFirebaseData(
            PushNotificationCommand command
    ) {
        Map<String, String> data =
                new HashMap<>(command.data());

        data.put("category", command.category().name());
        data.put("type", command.type().name());

        return data;
    }

    private record BatchResult(
            int successCount,
            int failureCount,
            Set<String> invalidInstallationIds
    ) {
    }
}