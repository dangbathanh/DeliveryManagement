package com.project.delivery.realtime.internal.service;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.realtime.api.dto.response.DeliveryTrackingRealtimeResponse;
import com.project.delivery.realtime.internal.model.RealtimeRecipientKey;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeliveryTrackingRealtimeDispatchService {

    public static final String CLIENT_DESTINATION =
            "/user/queue/delivery-tracking";

    public static final String BROKER_DESTINATION =
            "/queue/delivery-tracking";

    private final SimpMessagingTemplate messagingTemplate;

    public void sendToCustomer(
            Long customerId,
            DeliveryTrackingRealtimeResponse message
    ) {
        if (customerId == null) {
            return;
        }

        String recipient = RealtimeRecipientKey
                .of(AccountType.CUSTOMER, customerId)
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
                    customerId,
                    message.assignmentId(),
                    exception.getClass().getSimpleName()
            );
        }
    }
}