package com.project.delivery.customer.internal.service.impl;

import com.project.delivery.auth.api.dto.response.AuthTokenResponse;
import com.project.delivery.auth.api.model.AccountTokenData;
import com.project.delivery.auth.api.model.RefreshTokenAccountData;
import com.project.delivery.auth.api.service.RefreshSessionService;
import com.project.delivery.core.constant.AccountStatus;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.customer.internal.entity.Customer;
import com.project.delivery.customer.internal.repository.CustomerRepository;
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
class CustomerSessionServiceImplTest {

    private static final Long CUSTOMER_ID = 7L;
    private static final String REFRESH_TOKEN = "refresh-token";

    @Mock private CustomerRepository customerRepository;
    @Mock private RefreshSessionService refreshSessionService;
    @InjectMocks private CustomerSessionServiceImpl service;

    @BeforeEach
    void setUp() {
        when(refreshSessionService.getAccountFromRefreshToken(AccountType.CUSTOMER, REFRESH_TOKEN))
                .thenReturn(new RefreshTokenAccountData(AccountType.CUSTOMER, CUSTOMER_ID));
    }

    @Test
    void rotate_whenActive_rotatesWithoutRevoking() {
        AuthTokenResponse expected = new AuthTokenResponse("access", "refresh");
        when(customerRepository.findByIdForUpdate(CUSTOMER_ID))
                .thenReturn(Optional.of(customer(AccountStatus.ACTIVE, null)));
        when(refreshSessionService.rotateSession(
                AccountType.CUSTOMER, REFRESH_TOKEN, new AccountTokenData(CUSTOMER_ID, Set.of())))
                .thenReturn(expected);

        assertSame(expected, service.rotate(REFRESH_TOKEN));
        verify(refreshSessionService, never()).revokeAllSessions(any(), any());
    }

    @ParameterizedTest
    @EnumSource(value = AccountStatus.class, names = {"INACTIVE", "BANNED"})
    void rotate_whenNotActive_revokesSessionAndRejects(AccountStatus status) {
        when(customerRepository.findByIdForUpdate(CUSTOMER_ID))
                .thenReturn(Optional.of(customer(status, null)));

        BusinessException failure = assertThrows(BusinessException.class, () -> service.rotate(REFRESH_TOKEN));

        assertEquals(HttpStatus.FORBIDDEN, failure.getHttpStatus());
        assertEquals(expectedCode(status), failure.getCode());
        verify(refreshSessionService).revokeAllSessions(AccountType.CUSTOMER, CUSTOMER_ID);
        verify(refreshSessionService, never()).rotateSession(any(), anyString(), any());
    }

    @Test
    void rotate_whenSuspensionStillRunning_revokesSessionAndRejects() {
        when(customerRepository.findByIdForUpdate(CUSTOMER_ID)).thenReturn(Optional.of(
                customer(AccountStatus.SUSPENDED, Instant.now().plusSeconds(3600))));

        BusinessException failure = assertThrows(BusinessException.class, () -> service.rotate(REFRESH_TOKEN));

        assertEquals(ErrorCode.ACCOUNT_SUSPENDED, failure.getCode());
        verify(refreshSessionService).revokeAllSessions(AccountType.CUSTOMER, CUSTOMER_ID);
    }

    @Test
    void rotate_whenSuspensionExpired_restoresAndRotates() {
        Customer customer = customer(AccountStatus.SUSPENDED, Instant.now().minusSeconds(60));
        when(customerRepository.findByIdForUpdate(CUSTOMER_ID)).thenReturn(Optional.of(customer));

        service.rotate(REFRESH_TOKEN);

        assertEquals(AccountStatus.ACTIVE, customer.getAccountStatus());
        verify(refreshSessionService).rotateSession(
                AccountType.CUSTOMER, REFRESH_TOKEN, new AccountTokenData(CUSTOMER_ID, Set.of()));
        verify(refreshSessionService, never()).revokeAllSessions(any(), any());
    }

    @Test
    void rotate_whenAccountMissing_rejectsWithoutRevoking() {
        when(customerRepository.findByIdForUpdate(CUSTOMER_ID)).thenReturn(Optional.empty());

        BusinessException failure = assertThrows(BusinessException.class, () -> service.rotate(REFRESH_TOKEN));

        assertEquals(HttpStatus.UNAUTHORIZED, failure.getHttpStatus());
        assertEquals(ErrorCode.TOKEN_INVALID, failure.getCode());
        verify(refreshSessionService, never()).revokeAllSessions(any(), any());
    }

    private static String expectedCode(AccountStatus status) {
        return switch (status) {
            case INACTIVE -> ErrorCode.ACCOUNT_INACTIVE;
            case BANNED -> ErrorCode.ACCOUNT_BANNED;
            case SUSPENDED -> ErrorCode.ACCOUNT_SUSPENDED;
            case ACTIVE -> throw new IllegalArgumentException();
        };
    }

    private static Customer customer(AccountStatus status, Instant suspendedUntil) {
        Customer customer = Customer.builder()
                .accountStatus(status)
                .suspendedUntil(suspendedUntil)
                .build();
        customer.setId(CUSTOMER_ID);
        return customer;
    }
}
