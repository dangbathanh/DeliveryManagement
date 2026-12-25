package com.project.delivery.shipper.internal.service;

import com.project.delivery.auth.api.model.AccountTokenData;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShipperLoginAccountStateServiceTest {

    private static final Long SHIPPER_ID = 42L;

    @Mock
    private ShipperRepository shipperRepository;

    @InjectMocks
    private ShipperLoginAccountStateService service;

    @Test
    void loadEligibleAccount_whenAccountIsMissing_returnsBadCredentials() {
        when(shipperRepository.findById(SHIPPER_ID)).thenReturn(Optional.empty());

        BusinessException failure = assertThrows(
                BusinessException.class, () -> service.loadEligibleAccount(SHIPPER_ID)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, failure.getHttpStatus());
        assertEquals(ErrorCode.BAD_CREDENTIALS, failure.getCode());
    }

    @Test
    void loadEligibleAccount_whenAccountIsBanned_rejectsLogin() {
        stubAccount(Shipper.builder().accessStatus(ShipperAccessStatus.BANNED).build());

        assertLoginForbidden(ErrorCode.ACCOUNT_BANNED);
    }

    @Test
    void loadEligibleAccount_whenAccountIsInactive_rejectsLogin() {
        stubAccount(Shipper.builder().accessStatus(ShipperAccessStatus.INACTIVE).build());

        assertLoginForbidden(ErrorCode.ACCOUNT_INACTIVE);
    }

    @Test
    void loadEligibleAccount_whenSuspensionIsStillInEffect_rejectsLogin() {
        Shipper shipper = Shipper.builder()
                .accessStatus(ShipperAccessStatus.SUSPENDED)
                .onboardingStatus(ShipperOnboardingStatus.APPROVED)
                .suspendedUntil(Instant.now().plusSeconds(3600))
                .build();
        stubAccount(shipper);

        assertLoginForbidden(ErrorCode.ACCOUNT_SUSPENDED);
    }

    @Test
    void loadEligibleAccount_whenSuspensionHasExpired_restoresAccountAndAllowsLogin() {
        Shipper shipper = Shipper.builder()
                .accessStatus(ShipperAccessStatus.SUSPENDED)
                .onboardingStatus(ShipperOnboardingStatus.APPROVED)
                .suspendedUntil(Instant.now().minusSeconds(3600))
                .build();
        stubAccount(shipper);

        AccountTokenData account = service.loadEligibleAccount(SHIPPER_ID);

        assertEquals(ShipperAccessStatus.ACTIVE, shipper.getAccessStatus());
        assertNull(shipper.getSuspendedUntil());
        assertEquals(ShipperOnboardingStatus.APPROVED, shipper.getOnboardingStatus());
        assertEquals(new AccountTokenData(SHIPPER_ID, Set.of()), account);
    }

    @Test
    void loadEligibleAccount_whenAccessIsActiveAndProfileIsPending_allowsLogin() {
        Shipper shipper = Shipper.builder()
                .accessStatus(ShipperAccessStatus.ACTIVE)
                .onboardingStatus(ShipperOnboardingStatus.PENDING_PROFILE)
                .build();
        stubAccount(shipper);

        AccountTokenData account = service.loadEligibleAccount(SHIPPER_ID);

        assertEquals(new AccountTokenData(SHIPPER_ID, Set.of()), account);
    }

    private void stubAccount(Shipper shipper) {
        shipper.setId(SHIPPER_ID);
        when(shipperRepository.findById(SHIPPER_ID)).thenReturn(Optional.of(shipper));
    }

    private void assertLoginForbidden(String expectedErrorCode) {
        BusinessException failure = assertThrows(
                BusinessException.class, () -> service.loadEligibleAccount(SHIPPER_ID)
        );

        assertEquals(HttpStatus.FORBIDDEN, failure.getHttpStatus());
        assertEquals(expectedErrorCode, failure.getCode());
    }
}
