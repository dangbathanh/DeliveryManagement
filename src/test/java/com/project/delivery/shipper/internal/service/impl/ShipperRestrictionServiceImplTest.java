package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.security.AccessTokenRevocationService;
import com.project.delivery.shipper.api.event.ShipperOnlineStatusChangedEvent;
import com.project.delivery.shipper.api.model.BanShipperCommand;
import com.project.delivery.shipper.api.model.RestoreShipperCommand;
import com.project.delivery.shipper.api.model.SuspendShipperCommand;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.api.model.ShipperOnlineStatus;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.event.ShipperAccessChangedEvent;
import com.project.delivery.shipper.internal.mapper.ShipperRestrictionMapper;
import com.project.delivery.shipper.internal.model.ShipperAvailabilitySessionEndReason;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import com.project.delivery.shipper.internal.service.ShipperAvailabilitySessionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.RedisConnectionFailureException;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShipperRestrictionServiceImplTest {

    private static final long SHIPPER_ID = 42L;
    private static final long ADMIN_ID = 1L;

    @Mock
    private ShipperRepository shipperRepository;

    @Mock
    private ShipperRestrictionMapper shipperRestrictionMapper;

    @Mock
    private AccessTokenRevocationService accessTokenRevocationService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private ShipperAvailabilitySessionService availabilitySessionService;

    @InjectMocks
    private ShipperRestrictionServiceImpl service;

    private Shipper shipper;

    @BeforeEach
    void setUp() {
        shipper = Shipper.builder()
                .onboardingStatus(ShipperOnboardingStatus.APPROVED)
                .build();
        shipper.setId(SHIPPER_ID);
        shipper.completeKeycloakSync(true);
        when(shipperRepository.findByIdForUpdate(SHIPPER_ID)).thenReturn(Optional.of(shipper));
    }

    @Test
    void suspend_revokesTokensAndRequestsSync() {
        service.suspend(suspendCommand());

        verifyRestrictionRequested();
    }

    @Test
    void suspend_whenShipperIsOnline_keepsOfflineSideEffects() {
        shipper.changeOnlineStatus(ShipperOnlineStatus.ONLINE);

        service.suspend(suspendCommand());

        verify(availabilitySessionService).recordTransition(
                eq(SHIPPER_ID),
                eq(ShipperOnlineStatus.ONLINE),
                eq(ShipperOnlineStatus.OFFLINE),
                any(Instant.class),
                eq(ShipperAvailabilitySessionEndReason.ACCOUNT_SUSPENDED)
        );
        verify(eventPublisher).publishEvent(
                new ShipperOnlineStatusChangedEvent(SHIPPER_ID, ShipperOnlineStatus.OFFLINE)
        );
    }

    @Test
    void ban_revokesTokensAndRequestsSync() {
        service.ban(new BanShipperCommand(SHIPPER_ID, ADMIN_ID, "reason"));

        verifyRestrictionRequested();
    }

    @Test
    void restore_requestsSyncWithoutRevokingTokens() {
        shipper.ban("reason", ADMIN_ID, Instant.now());
        shipper.completeKeycloakSync(false);

        service.restore(new RestoreShipperCommand(SHIPPER_ID, ADMIN_ID));

        assertAll(
                () -> assertTrue(shipper.isLoginAllowed()),
                () -> assertTrue(shipper.isKeycloakSyncPending())
        );
        verify(eventPublisher).publishEvent(new ShipperAccessChangedEvent(SHIPPER_ID));
        verifyNoInteractions(accessTokenRevocationService);
    }

    @Test
    void suspend_whenRedisIsUnavailable_failsWithoutRequestingSync() {
        doThrow(new RedisConnectionFailureException("Redis is down"))
                .when(accessTokenRevocationService)
                .revokeIssuedBefore(eq(AccountType.SHIPPER), eq(SHIPPER_ID), any(Instant.class));
        SuspendShipperCommand command = suspendCommand();

        assertThrows(RedisConnectionFailureException.class, () -> service.suspend(command));

        verifyNoInteractions(eventPublisher);
    }

    private SuspendShipperCommand suspendCommand() {
        return new SuspendShipperCommand(
                SHIPPER_ID,
                ADMIN_ID,
                "reason",
                Instant.now().plusSeconds(3600)
        );
    }

    private void verifyRestrictionRequested() {
        assertAll(
                () -> assertFalse(shipper.isLoginAllowed()),
                () -> assertTrue(shipper.isKeycloakSyncPending())
        );
        verify(accessTokenRevocationService).revokeIssuedBefore(
                eq(AccountType.SHIPPER), eq(SHIPPER_ID), any(Instant.class)
        );
        verify(eventPublisher).publishEvent(new ShipperAccessChangedEvent(SHIPPER_ID));
    }
}
