package com.project.delivery.shipper.internal.service;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.internal.constant.ShipperRegistrationErrorCode;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.model.*;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShipperRegistrationAccountTransactionalServiceTest {
    private static final Long SHIPPER_ID = 10L;
    private static final String EMAIL = "shipper@example.com";
    private static final String PHONE_NUMBER = "0901234567";
    private static final String PASSWORD_HASH = "encoded-password";

    @Mock
    private ShipperRepository shipperRepository;
    @InjectMocks
    private ShipperRegistrationAccountTransactionalService service;

    @Test
    void createAccount_whenIdentifiersAreAvailable_savesAndReturnsAccount() {
        when(shipperRepository.saveAndFlush(any(Shipper.class)))
                .thenAnswer(invocation -> {
                    Shipper shipper = invocation.getArgument(0);
                    shipper.setId(SHIPPER_ID);
                    return shipper;
                });

        CreatedShipperAccount result = service.createAccount(pending());

        ArgumentCaptor<Shipper> captor = ArgumentCaptor.forClass(Shipper.class);
        verify(shipperRepository).saveAndFlush(captor.capture());
        Shipper saved = captor.getValue();
        assertAll(
                () -> assertEquals(SHIPPER_ID, result.shipperId()),
                () -> assertEquals(ShipperAccessStatus.ACTIVE, result.accessStatus()),
                () -> assertEquals(EMAIL, saved.getEmail()),
                () -> assertEquals(PHONE_NUMBER, saved.getPhoneNumber()),
                () -> assertEquals(PASSWORD_HASH, saved.getPassword()),
                () -> assertEquals(ShipperAccessStatus.ACTIVE, saved.getAccessStatus()),
                () -> assertEquals(ShipperOnboardingStatus.PENDING_PROFILE, saved.getOnboardingStatus())
        );
        InOrder order = inOrder(shipperRepository);
        order.verify(shipperRepository).existsByEmail(EMAIL);
        order.verify(shipperRepository).existsByPhoneNumber(PHONE_NUMBER);
        order.verify(shipperRepository).saveAndFlush(saved);
    }

    @Test
    void createAccount_whenEmailExists_throwsAndStopsChecking() {
        when(shipperRepository.existsByEmail(EMAIL)).thenReturn(true);
        assertBusinessException(
                ShipperRegistrationErrorCode.SHIPPER_EMAIL_EXISTS,
                () -> service.createAccount(pending())
        );
        verify(shipperRepository).existsByEmail(EMAIL);
        verify(shipperRepository, never()).existsByPhoneNumber(any());
        verify(shipperRepository, never()).saveAndFlush(any());
    }

    @Test
    void createAccount_whenPhoneExists_throwsWithoutSaving() {
        when(shipperRepository.existsByPhoneNumber(PHONE_NUMBER)).thenReturn(true);
        assertBusinessException(
                ShipperRegistrationErrorCode.SHIPPER_PHONE_EXISTS,
                () -> service.createAccount(pending())
        );
        InOrder order = inOrder(shipperRepository);
        order.verify(shipperRepository).existsByEmail(EMAIL);
        order.verify(shipperRepository).existsByPhoneNumber(PHONE_NUMBER);
        verify(shipperRepository, never()).saveAndFlush(any());
    }

    @Test
    void createAccount_whenRepositoryFails_propagatesException() {
        RuntimeException failure = new RuntimeException("Database failure");
        when(shipperRepository.saveAndFlush(any(Shipper.class))).thenThrow(failure);
        assertSame(failure, assertThrows(
                RuntimeException.class,
                () -> service.createAccount(pending())
        ));
    }

    @Test
    void createAccount_whenPendingIsNotShipper_throwsException() {
        ShipperPendingRegistration invalid = mock(ShipperPendingRegistration.class);
        when(invalid.accountType()).thenReturn(AccountType.CUSTOMER);
        assertThrows(IllegalArgumentException.class, () -> service.createAccount(invalid));
        verify(shipperRepository, never()).saveAndFlush(any());
    }

    private ShipperPendingRegistration pending() {
        return ShipperPendingRegistration.start(
                AccountType.SHIPPER,
                EMAIL,
                new ShipperRegistrationData(PHONE_NUMBER, PASSWORD_HASH),
                "encoded-otp",
                Instant.now()
        );
    }

    private void assertBusinessException(String code, Executable executable) {
        BusinessException exception = assertThrows(BusinessException.class, executable);
        assertEquals(code, exception.getCode());
    }
}
