package com.project.order_and_delivery_management.realtime.internal.service;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.realtime.api.dto.response.RealtimeUpdateResponse;
import com.project.order_and_delivery_management.realtime.internal.model.RealtimeRecipientKey;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class RealtimeDispatchService {

    public static final String CLIENT_USER_DESTINATION =
            "/user/queue/realtime";

    public static final String BROKER_USER_DESTINATION =
            "/queue/realtime";

    public static final String ADMIN_DESTINATION =
            "/topic/admin/operations";

    private final SimpMessagingTemplate messagingTemplate;

    public void sendToCustomers(
            Long customerId,
            Long receiverCustomerId,
            RealtimeUpdateResponse message
    ) {
        Set<Long> recipientIds = new LinkedHashSet<>();

        if (customerId != null) {
            recipientIds.add(customerId);
        }

        if (receiverCustomerId != null) {
            recipientIds.add(receiverCustomerId);
        }

        for (Long recipientId : recipientIds) {
            sendToUser(
                    AuthDomain.CUSTOMER,
                    recipientId,
                    message
            );
        }
    }

    public void sendToShipper(
            Long shipperId,
            RealtimeUpdateResponse message
    ) {
        if (shipperId == null) {
            return;
        }

        sendToUser(
                AuthDomain.SHIPPER,
                shipperId,
                message
        );
    }

    public void sendToAdmin(
            RealtimeUpdateResponse message
    ) {
        try {
            messagingTemplate.convertAndSend(
                    ADMIN_DESTINATION,
                    message
            );
        } catch (RuntimeException exception) {
            log.warn(
                    "Realtime Admin dispatch failed. messageId={}, eventType={}, exceptionType={}",
                    message.messageId(),
                    message.eventType(),
                    exception.getClass().getSimpleName()
            );
        }
    }

    private void sendToUser(
            AuthDomain domain,
            Long subjectId,
            RealtimeUpdateResponse message
    ) {
        String recipient = RealtimeRecipientKey
                .of(domain, subjectId)
                .value();

        try {
            messagingTemplate.convertAndSendToUser(
                    recipient,
                    BROKER_USER_DESTINATION,
                    message
            );
        } catch (RuntimeException exception) {
            log.warn(
                    "Realtime user dispatch failed. domain={}, subjectId={}, messageId={}, eventType={}, exceptionType={}",
                    domain,
                    subjectId,
                    message.messageId(),
                    message.eventType(),
                    exception.getClass().getSimpleName()
            );
        }
    }
}