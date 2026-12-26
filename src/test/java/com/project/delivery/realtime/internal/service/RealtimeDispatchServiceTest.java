package com.project.delivery.realtime.internal.service;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.RealtimeEventType;
import com.project.delivery.core.constant.RealtimeResourceType;
import com.project.delivery.core.service.RedisService;
import com.project.delivery.realtime.api.dto.response.DeliveryTrackingRealtimeResponse;
import com.project.delivery.realtime.api.dto.response.RealtimeUpdateResponse;
import com.project.delivery.realtime.internal.constant.RealtimeRedisChannels;
import com.project.delivery.realtime.internal.model.DeliveryTrackingBroadcast;
import com.project.delivery.realtime.internal.model.RealtimeRecipientKey;
import com.project.delivery.realtime.internal.model.RealtimeUserBroadcast;
import org.junit.jupiter.api.Test;
import org.springframework.dao.QueryTimeoutException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

class RealtimeDispatchServiceTest {

    private static final Long CUSTOMER_ID = 42L;
    private static final Long SHIPPER_ID = 7L;

    private final RedisService redisService = mock();
    private final RealtimeDispatchService dispatchService = new RealtimeDispatchService(redisService);
    private final DeliveryTrackingRealtimeDispatchService trackingDispatchService =
            new DeliveryTrackingRealtimeDispatchService(redisService);

    @Test
    void sendToCustomer_publishesCustomerRecipientToUserChannel() {
        RealtimeUpdateResponse message = update();

        dispatchService.sendToCustomer(CUSTOMER_ID, message);

        verify(redisService).publish(
                RealtimeRedisChannels.USER_UPDATE,
                new RealtimeUserBroadcast(RealtimeRecipientKey.of(AccountType.CUSTOMER, CUSTOMER_ID), message));
        verifyNoMoreInteractions(redisService);
    }

    @Test
    void sendToShipper_publishesShipperRecipientToUserChannel() {
        RealtimeUpdateResponse message = update();

        dispatchService.sendToShipper(SHIPPER_ID, message);

        verify(redisService).publish(
                RealtimeRedisChannels.USER_UPDATE,
                new RealtimeUserBroadcast(RealtimeRecipientKey.of(AccountType.SHIPPER, SHIPPER_ID), message));
        verifyNoMoreInteractions(redisService);
    }

    @Test
    void sendToAdmin_publishesToAdminChannel() {
        RealtimeUpdateResponse message = update();

        dispatchService.sendToAdmin(message);

        verify(redisService).publish(RealtimeRedisChannels.ADMIN_UPDATE, message);
        verifyNoMoreInteractions(redisService);
    }

    @Test
    void sendTracking_publishesToTrackingChannel() {
        DeliveryTrackingRealtimeResponse message = tracking();

        trackingDispatchService.sendToCustomer(CUSTOMER_ID, message);

        verify(redisService).publish(
                RealtimeRedisChannels.TRACKING,
                new DeliveryTrackingBroadcast(CUSTOMER_ID, message));
        verifyNoMoreInteractions(redisService);
    }

    @Test
    void missingRecipient_publishesNothing() {
        dispatchService.sendToCustomer(null, update());
        dispatchService.sendToShipper(null, update());
        trackingDispatchService.sendToCustomer(null, tracking());

        verifyNoInteractions(redisService);
    }

    @Test
    void redisFailure_isNotThrownToCaller() {
        doThrow(new QueryTimeoutException("Redis command timed out"))
                .when(redisService).publish(anyString(), any());

        assertDoesNotThrow(() -> dispatchService.sendToCustomer(CUSTOMER_ID, update()));
        assertDoesNotThrow(() -> dispatchService.sendToShipper(SHIPPER_ID, update()));
        assertDoesNotThrow(() -> dispatchService.sendToAdmin(update()));
        assertDoesNotThrow(() -> trackingDispatchService.sendToCustomer(CUSTOMER_ID, tracking()));
    }

    private static RealtimeUpdateResponse update() {
        return new RealtimeUpdateResponse(
                UUID.randomUUID(), RealtimeResourceType.ORDER, RealtimeEventType.ORDER_ASSIGNED,
                1L, 2L, null, null, Instant.now());
    }

    private static DeliveryTrackingRealtimeResponse tracking() {
        Instant now = Instant.now();
        return new DeliveryTrackingRealtimeResponse(
                UUID.randomUUID(), 1L, 2L,
                new BigDecimal("10.5"), new BigDecimal("106.5"), new BigDecimal("5.0"),
                now, now, now.plusSeconds(45));
    }
}
