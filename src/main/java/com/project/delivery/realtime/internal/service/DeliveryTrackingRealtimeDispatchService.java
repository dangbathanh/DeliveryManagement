package com.project.delivery.realtime.internal.service;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.realtime.api.dto.response.DeliveryTrackingRealtimeResponse;
import com.project.delivery.realtime.internal.model.RealtimeRecipientKey;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeliveryTrackingRealtimeDispatchService {

    public static final String CLIENT_DESTINATION =
            "/user/queue/delivery-tracking";

    public static final String BROKER_DESTINATION =
            "/queue/delivery-tracking";

    private final SimpMessagingTemplate messagingTemplate;

    public void sendToCustomers(
            Long customerId,
            Long receiverCustomerId,
            DeliveryTrackingRealtimeResponse message
    ) {
        Set<Long> recipients = new LinkedHashSet<>();

        if (customerId != null) {
            recipients.add(customerId);
        }

        if (receiverCustomerId != null) {
            recipients.add(receiverCustomerId);
        }

        for (Long recipientId : recipients) {
            String recipient = RealtimeRecipientKey
                    .of(AccountType.CUSTOMER, recipientId)
                    .value();

            try {
                messagingTemplate.convertAndSendToUser(
                        recipient,
                        BROKER_DESTINATION,
                        message
                );
            } catch (RuntimeException exception) {
                log.warn(
                        "Delivery tracking dispatch failed. customerId={}, assignmentId={}, exceptionType={}",
                        recipientId,
                        message.assignmentId(),
                        exception.getClass().getSimpleName()
                );
            }
        }
    }
}