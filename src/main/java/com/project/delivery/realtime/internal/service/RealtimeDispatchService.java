package com.project.delivery.realtime.internal.service;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.service.RedisService;
import com.project.delivery.realtime.api.dto.response.RealtimeUpdateResponse;
import com.project.delivery.realtime.internal.constant.RealtimeRedisChannels;
import com.project.delivery.realtime.internal.model.RealtimeRecipientKey;
import com.project.delivery.realtime.internal.model.RealtimeUserBroadcast;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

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

    private final RedisService redisService;

    public void sendToCustomer(
            Long customerId,
            RealtimeUpdateResponse message
    ) {
        if (customerId == null) {
            return;
        }

        sendToUser(
                AccountType.CUSTOMER,
                customerId,
                message
        );
    }

    public void sendToShipper(
            Long shipperId,
            RealtimeUpdateResponse message
    ) {
        if (shipperId == null) {
            return;
        }

        sendToUser(
                AccountType.SHIPPER,
                shipperId,
                message
        );
    }

    public void sendToAdmin(
            RealtimeUpdateResponse message
    ) {
        try {
            redisService.publish(
                    RealtimeRedisChannels.ADMIN_UPDATE,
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
            AccountType domain,
            Long subjectId,
            RealtimeUpdateResponse message
    ) {
        RealtimeRecipientKey recipient =
                RealtimeRecipientKey.of(domain, subjectId);

        try {
            redisService.publish(
                    RealtimeRedisChannels.USER_UPDATE,
                    new RealtimeUserBroadcast(recipient, message)
            );
        } catch (RuntimeException exception) {
            log.warn(
                    "Realtime user dispatch failed. accountType={}, subjectId={}, messageId={}, eventType={}, exceptionType={}",
                    domain,
                    subjectId,
                    message.messageId(),
                    message.eventType(),
                    exception.getClass().getSimpleName()
            );
        }
    }
}