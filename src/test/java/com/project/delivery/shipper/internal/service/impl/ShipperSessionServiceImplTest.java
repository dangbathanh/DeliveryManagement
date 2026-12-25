package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.auth.api.dto.response.AuthTokenResponse;
import com.project.delivery.auth.api.model.AccountTokenData;
import com.project.delivery.auth.api.model.RefreshTokenAccountData;
import com.project.delivery.auth.api.service.RefreshSessionService;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShipperSessionServiceImplTest {

    private static final Long SHIPPER_ID = 9L;
    private static final String REFRESH_TOKEN = "refresh-token";

    @Mock private ShipperRepository shipperRepository;
    @Mock private RefreshSessionService refreshSessionService;
    @InjectMocks private ShipperSessionServiceImpl service;

    @BeforeEach
    void setUp() {
        when(refreshSessionService.getAccountFromRefreshToken(AccountType.SHIPPER, REFRESH_TOKEN))
                .thenReturn(new RefreshTokenAccountData(AccountType.SHIPPER, SHIPPER_ID));
    }

    @Test
    void rotate_whenActive_rotatesWithoutRevoking() {
        AuthTokenResponse expected = new AuthTokenResponse("access", "refresh");
        when(shipperRepository.findByIdForUpdate(SHIPPER_ID))
                .thenReturn(Optional.of(shipper(ShipperAccessStatus.ACTIVE, null)));
        when(refreshSessionService.rotateSession(
                AccountType.SHIPPER, REFRESH_TOKEN, new AccountTokenData(SHIPPER_ID, Set.of())))
                .thenReturn(expected);

        assertSame(expected, service.rotate(REFRESH_TOKEN));
        verify(refreshSessionService, never()).revokeAllSessions(any(), any());
    }

    @ParameterizedTest
    @EnumSource(value = ShipperAccessStatus.class, names = {"INACTIVE", "BANNED"})
    void rotate_whenNotActive_revokesSessionAndRejects(ShipperAccessStatus status) {
        when(shipperRepository.findByIdForUpdate(SHIPPER_ID))
                .thenReturn(Optional.of(shipper(status, null)));

        BusinessException failure = assertThrows(BusinessException.class, () -> service.rotate(REFRESH_TOKEN));

        assertEquals(HttpStatus.FORBIDDEN, failure.getHttpStatus());
        assertEquals(expectedCode(status), failure.getCode());
        verify(refreshSessionService).revokeAllSessions(AccountType.SHIPPER, SHIPPER_ID);
        verify(refreshSessionService, never()).rotateSession(any(), anyString(), any());
    }

    @Test
    void rotate_whenSuspensionStillRunning_revokesSessionAndRejects() {
        when(shipperRepository.findByIdForUpdate(SHIPPER_ID)).thenReturn(Optional.of(
                shipper(ShipperAccessStatus.SUSPENDED, Instant.now().plusSeconds(3600))));

        BusinessException failure = assertThrows(BusinessException.class, () -> service.rotate(REFRESH_TOKEN));

        assertEquals(ErrorCode.ACCOUNT_SUSPENDED, failure.getCode());
        verify(refreshSessionService).revokeAllSessions(AccountType.SHIPPER, SHIPPER_ID);
    }

    @Test
    void rotate_whenSuspensionExpired_restoresAndRotates() {
        Shipper shipper = shipper(ShipperAccessStatus.SUSPENDED, Instant.now().minusSeconds(60));
        when(shipperRepository.findByIdForUpdate(SHIPPER_ID)).thenReturn(Optional.of(shipper));

        service.rotate(REFRESH_TOKEN);

        assertEquals(ShipperAccessStatus.ACTIVE, shipper.getAccessStatus());
        verify(refreshSessionService).rotateSession(
                AccountType.SHIPPER, REFRESH_TOKEN, new AccountTokenData(SHIPPER_ID, Set.of()));
        verify(refreshSessionService, never()).revokeAllSessions(any(), any());
    }

    @Test
    void rotate_whenAccountMissing_rejectsWithoutRevoking() {
        when(shipperRepository.findByIdForUpdate(SHIPPER_ID)).thenReturn(Optional.empty());

        BusinessException failure = assertThrows(BusinessException.class, () -> service.rotate(REFRESH_TOKEN));

        assertEquals(HttpStatus.UNAUTHORIZED, failure.getHttpStatus());
        assertEquals(ErrorCode.TOKEN_INVALID, failure.getCode());
        verify(refreshSessionService, never()).revokeAllSessions(any(), any());
    }

    private static String expectedCode(ShipperAccessStatus status) {
        return switch (status) {
            case INACTIVE -> ErrorCode.ACCOUNT_INACTIVE;
            case BANNED -> ErrorCode.ACCOUNT_BANNED;
            case SUSPENDED -> ErrorCode.ACCOUNT_SUSPENDED;
            case ACTIVE -> throw new IllegalArgumentException();
        };
    }

    private static Shipper shipper(ShipperAccessStatus status, Instant suspendedUntil) {
        Shipper shipper = Shipper.builder()
                .accessStatus(status)
                .onboardingStatus(ShipperOnboardingStatus.APPROVED)
                .suspendedUntil(suspendedUntil)
                .build();
        shipper.setId(SHIPPER_ID);
        return shipper;
    }
}
