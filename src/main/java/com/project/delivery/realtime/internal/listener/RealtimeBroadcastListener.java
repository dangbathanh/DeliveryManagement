package com.project.delivery.realtime.internal.listener;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.realtime.api.dto.response.RealtimeUpdateResponse;
import com.project.delivery.realtime.internal.constant.RealtimeRedisChannels;
import com.project.delivery.realtime.internal.model.DeliveryTrackingBroadcast;
import com.project.delivery.realtime.internal.model.RealtimeRecipientKey;
import com.project.delivery.realtime.internal.model.RealtimeUserBroadcast;
import com.project.delivery.realtime.internal.service.DeliveryTrackingRealtimeDispatchService;
import com.project.delivery.realtime.internal.service.RealtimeDispatchService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.annotation.RedisListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeTypeUtils;

@Component
@RequiredArgsConstructor
public class RealtimeBroadcastListener {

    private final SimpMessagingTemplate messagingTemplate;

    @RedisListener(
            topic = RealtimeRedisChannels.USER_UPDATE,
            consumes = MimeTypeUtils.APPLICATION_JSON_VALUE
    )
    public void handleUserUpdate(RealtimeUserBroadcast broadcast) {
        messagingTemplate.convertAndSendToUser(
                broadcast.recipient().value(),
                RealtimeDispatchService.BROKER_USER_DESTINATION,
                broadcast.message()
        );
    }

    @RedisListener(
            topic = RealtimeRedisChannels.ADMIN_UPDATE,
            consumes = MimeTypeUtils.APPLICATION_JSON_VALUE
    )
    public void handleAdminUpdate(RealtimeUpdateResponse message) {
        messagingTemplate.convertAndSend(
                RealtimeDispatchService.ADMIN_DESTINATION,
                message
        );
    }

    @RedisListener(
            topic = RealtimeRedisChannels.TRACKING,
            consumes = MimeTypeUtils.APPLICATION_JSON_VALUE
    )
    public void handleTracking(DeliveryTrackingBroadcast broadcast) {
        String recipient = RealtimeRecipientKey
                .of(AccountType.CUSTOMER, broadcast.customerId())
                .value();

        messagingTemplate.convertAndSendToUser(
                recipient,
                DeliveryTrackingRealtimeDispatchService.BROKER_DESTINATION,
                broadcast.message()
        );
    }
}
