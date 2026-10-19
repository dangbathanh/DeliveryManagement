package com.project.order_and_delivery_management.realtime.internal.service;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.realtime.api.dto.response.DeliveryTrackingRealtimeResponse;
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
                    .of(AuthDomain.CUSTOMER, recipientId)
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