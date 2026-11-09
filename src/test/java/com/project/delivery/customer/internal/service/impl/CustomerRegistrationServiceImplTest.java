package com.project.delivery.customer.internal.service.impl;

import com.project.delivery.core.constant.AccountStatus;
import com.project.delivery.customer.api.dto.request.CustomerRegisterRequest;
import com.project.delivery.customer.api.dto.request.CustomerResendRegistrationOtpRequest;
import com.project.delivery.customer.api.dto.request.CustomerVerifyRegistrationOtpRequest;
import com.project.delivery.customer.api.dto.response.CustomerRegistrationOtpResponse;
import com.project.delivery.customer.internal.mapper.CustomerRegistrationOtpMapper;
import com.project.delivery.customer.internal.model.CreatedCustomerAccount;
import com.project.delivery.customer.internal.model.CustomerPendingRegistration;
import com.project.delivery.customer.internal.model.CustomerRegistrationData;
import com.project.delivery.customer.internal.model.PendingRegistrationWriteResult;
import com.project.delivery.customer.internal.model.RegistrationOtpRotationResult;
import com.project.delivery.customer.internal.service.CustomerPendingRegistrationService;
import com.project.delivery.customer.internal.service.CustomerRegistrationAccountTransactionalService;
import com.project.delivery.customer.internal.service.CustomerRegistrationOtpEmailService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit test cho luồng điều phối đăng ký Customer.
 *
 * Kiểm tra:
 * - Register mới/cập nhật pending và gửi OTP.
 * - Cleanup pending khi gửi OTP đầu tiên thất bại.
 * - Verify OTP: claim, tạo account, consume hoặc release khi lỗi.
 * - Không release claim sau khi account đã commit.
 * - Resend OTP và không rollback OTP mới khi gửi email thất bại.
 *
 * Các dependency DB, Redis, password encoder, email và mapper đều được mock.
 */

@ExtendWith(MockitoExtension.class)
class CustomerRegistrationServiceImplTest {

    private static final String NORMALIZED_EMAIL =
            "customer@example.com";
    private static final String NORMALIZED_PHONE_NUMBER =
            "0901234567";
    private static final String NORMALIZED_USERNAME =
            "customer-name";

    private static final String RAW_PASSWORD =
            "raw-password";
    private static final String ENCODED_PASSWORD =
            "encoded-password";

    private static final String RAW_OTP =
            "123456";
    private static final String ENCODED_OTP =
            "encoded-otp";

    private static final Locale LOCALE = Locale.ENGLISH;

    @Mock
    private CustomerRegistrationAccountTransactionalService
            accountService;

    @Mock
    private CustomerPendingRegistrationService pendingService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private CustomerRegistrationOtpEmailService emailService;

    @Mock
    private CustomerRegistrationOtpMapper mapper;

    @InjectMocks
    private CustomerRegistrationServiceImpl service;

    @Test
    void register_whenPendingIsCreated_sendsOtpAndReturnsResponse() {
        // Arrange
        CustomerRegisterRequest request = registrationRequest();
        CustomerPendingRegistration pending = pendingRegistration();

        PendingRegistrationWriteResult writeResult =
                PendingRegistrationWriteResult.created(
                        pending,
                        RAW_OTP
                );

        CustomerRegistrationOtpResponse expectedResponse =
                registrationResponse();

        when(passwordEncoder.encode(RAW_PASSWORD))
                .thenReturn(ENCODED_PASSWORD);

        when(pendingService.createOrUpdate(
                eq(NORMALIZED_EMAIL),
                any(CustomerRegistrationData.class)
        )).thenReturn(writeResult);

        when(mapper.toResponse(pending))
                .thenReturn(expectedResponse);

        // Act
        CustomerRegistrationOtpResponse actualResponse =
                service.register(request, LOCALE);

        // Assert
        verify(accountService).rejectIfCustomerExists(
                NORMALIZED_EMAIL,
                NORMALIZED_PHONE_NUMBER,
                NORMALIZED_USERNAME
        );

        verify(passwordEncoder).encode(RAW_PASSWORD);

        ArgumentCaptor<CustomerRegistrationData> dataCaptor =
                ArgumentCaptor.forClass(
                        CustomerRegistrationData.class
                );

        verify(pendingService).createOrUpdate(
                eq(NORMALIZED_EMAIL),
                dataCaptor.capture()
        );

        CustomerRegistrationData capturedData =
                dataCaptor.getValue();

        assertAll(
                () -> assertEquals(
                        NORMALIZED_PHONE_NUMBER,
                        capturedData.phoneNumber()
                ),
                () -> assertEquals(
                        NORMALIZED_USERNAME,
                        capturedData.username()
                ),
                () -> assertEquals(
                        ENCODED_PASSWORD,
                        capturedData.passwordHash()
                ),
                () -> assertSame(
                        expectedResponse,
                        actualResponse
                )
        );

        verify(emailService).sendRegistrationOtp(
                NORMALIZED_EMAIL,
                RAW_OTP,
                LOCALE
        );

        verify(mapper).toResponse(pending);
    }

    @Test
    void register_whenPendingAlreadyExists_doesNotSendInitialOtp() {
        // Arrange
        CustomerRegisterRequest request = registrationRequest();
        CustomerPendingRegistration pending = pendingRegistration();

        PendingRegistrationWriteResult writeResult =
                PendingRegistrationWriteResult.updated(pending);

        CustomerRegistrationOtpResponse expectedResponse =
                registrationResponse();

        when(passwordEncoder.encode(RAW_PASSWORD))
                .thenReturn(ENCODED_PASSWORD);

        when(pendingService.createOrUpdate(
                eq(NORMALIZED_EMAIL),
                any(CustomerRegistrationData.class)
        )).thenReturn(writeResult);

        when(mapper.toResponse(pending))
                .thenReturn(expectedResponse);

        // Act
        CustomerRegistrationOtpResponse actualResponse =
                service.register(request, LOCALE);

        // Assert
        assertSame(expectedResponse, actualResponse);

        verify(emailService, never()).sendRegistrationOtp(
                any(),
                any(),
                any()
        );

        verify(pendingService, never()).removeCreated(any());
        verify(mapper).toResponse(pending);
    }

    @Test
    void register_whenAccountAlreadyExists_stopsRegistrationFlow() {
        // Arrange
        CustomerRegisterRequest request = registrationRequest();

        RuntimeException accountExistsFailure =
                new RuntimeException("Account already exists");

        doThrow(accountExistsFailure)
                .when(accountService)
                .rejectIfCustomerExists(
                        NORMALIZED_EMAIL,
                        NORMALIZED_PHONE_NUMBER,
                        NORMALIZED_USERNAME
                );

        // Act
        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> service.register(request, LOCALE)
        );

        // Assert
        assertSame(accountExistsFailure, thrown);

        verifyNoInteractions(
                passwordEncoder,
                pendingService,
                emailService,
                mapper
        );
    }

    @Test
    void register_whenInitialEmailFails_removesCreatedPendingAndRethrows() {
        // Arrange
        CustomerRegisterRequest request = registrationRequest();
        CustomerPendingRegistration pending = pendingRegistration();

        PendingRegistrationWriteResult writeResult =
                PendingRegistrationWriteResult.created(
                        pending,
                        RAW_OTP
                );

        RuntimeException emailFailure =
                new RuntimeException("Email failed");

        when(passwordEncoder.encode(RAW_PASSWORD))
                .thenReturn(ENCODED_PASSWORD);

        when(pendingService.createOrUpdate(
                eq(NORMALIZED_EMAIL),
                any(CustomerRegistrationData.class)
        )).thenReturn(writeResult);

        doThrow(emailFailure)
                .when(emailService)
                .sendRegistrationOtp(
                        NORMALIZED_EMAIL,
                        RAW_OTP,
                        LOCALE
                );

        // Act
        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> service.register(request, LOCALE)
        );

        // Assert
        assertSame(emailFailure, thrown);

        verify(pendingService).removeCreated(pending);
        verifyNoInteractions(mapper);
    }

    @Test
    void register_whenEmailAndCleanupFail_throwsCleanupFailureWithSuppressedEmailFailure() {
        // Arrange
        CustomerRegisterRequest request = registrationRequest();
        CustomerPendingRegistration pending = pendingRegistration();

        PendingRegistrationWriteResult writeResult =
                PendingRegistrationWriteResult.created(
                        pending,
                        RAW_OTP
                );

        RuntimeException emailFailure =
                new RuntimeException("Email failed");

        RuntimeException cleanupFailure =
                new RuntimeException("Cleanup failed");

        when(passwordEncoder.encode(RAW_PASSWORD))
                .thenReturn(ENCODED_PASSWORD);

        when(pendingService.createOrUpdate(
                eq(NORMALIZED_EMAIL),
                any(CustomerRegistrationData.class)
        )).thenReturn(writeResult);

        doThrow(emailFailure)
                .when(emailService)
                .sendRegistrationOtp(
                        NORMALIZED_EMAIL,
                        RAW_OTP,
                        LOCALE
                );

        doThrow(cleanupFailure)
                .when(pendingService)
                .removeCreated(pending);

        // Act
        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> service.register(request, LOCALE)
        );

        // Assert
        assertAll(
                () -> assertSame(cleanupFailure, thrown),
                () -> assertEquals(
                        1,
                        thrown.getSuppressed().length
                ),
                () -> assertSame(
                        emailFailure,
                        thrown.getSuppressed()[0]
                )
        );

        verifyNoInteractions(mapper);
    }

    @Test
    void verifyOtp_whenAccountCreationSucceeds_consumesClaimedPending() {
        // Arrange
        CustomerVerifyRegistrationOtpRequest request =
                verifyOtpRequest();

        CustomerPendingRegistration claimed =
                claimedRegistration();

        CreatedCustomerAccount createdAccount =
                new CreatedCustomerAccount(
                        10L,
                        AccountStatus.ACTIVE
                );

        when(pendingService.claimVerification(
                NORMALIZED_EMAIL,
                RAW_OTP
        )).thenReturn(claimed);

        when(accountService.createAccount(claimed))
                .thenReturn(createdAccount);

        // Act
        service.verifyOtp(request);

        // Assert
        InOrder callOrder = inOrder(
                pendingService,
                accountService
        );

        callOrder.verify(pendingService)
                .claimVerification(
                        NORMALIZED_EMAIL,
                        RAW_OTP
                );

        callOrder.verify(accountService)
                .createAccount(claimed);

        callOrder.verify(pendingService)
                .consume(claimed);

        verify(pendingService, never())
                .releaseVerification(any());
    }

    @Test
    void verifyOtp_whenAccountCreationFails_releasesClaimAndRethrows() {
        // Arrange
        CustomerVerifyRegistrationOtpRequest request =
                verifyOtpRequest();

        CustomerPendingRegistration claimed =
                claimedRegistration();

        RuntimeException accountCreationFailure =
                new RuntimeException("Account creation failed");

        when(pendingService.claimVerification(
                NORMALIZED_EMAIL,
                RAW_OTP
        )).thenReturn(claimed);

        when(accountService.createAccount(claimed))
                .thenThrow(accountCreationFailure);

        // Act
        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> service.verifyOtp(request)
        );

        // Assert
        assertSame(accountCreationFailure, thrown);

        verify(pendingService)
                .releaseVerification(claimed);

        verify(pendingService, never())
                .consume(any());
    }

    @Test
    void verifyOtp_whenAccountCreationAndReleaseFail_throwsReleaseFailureWithSuppressedCreationFailure() {
        // Arrange
        CustomerVerifyRegistrationOtpRequest request =
                verifyOtpRequest();

        CustomerPendingRegistration claimed =
                claimedRegistration();

        RuntimeException accountCreationFailure =
                new RuntimeException("Account creation failed");

        RuntimeException releaseFailure =
                new RuntimeException("Release failed");

        when(pendingService.claimVerification(
                NORMALIZED_EMAIL,
                RAW_OTP
        )).thenReturn(claimed);

        when(accountService.createAccount(claimed))
                .thenThrow(accountCreationFailure);

        doThrow(releaseFailure)
                .when(pendingService)
                .releaseVerification(claimed);

        // Act
        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> service.verifyOtp(request)
        );

        // Assert
        assertAll(
                () -> assertSame(releaseFailure, thrown),
                () -> assertEquals(
                        1,
                        thrown.getSuppressed().length
                ),
                () -> assertSame(
                        accountCreationFailure,
                        thrown.getSuppressed()[0]
                )
        );

        verify(pendingService, never())
                .consume(any());
    }

    @Test
    void verifyOtp_whenConsumeFails_doesNotReleaseCommittedRegistration() {
        // Arrange
        CustomerVerifyRegistrationOtpRequest request =
                verifyOtpRequest();

        CustomerPendingRegistration claimed =
                claimedRegistration();

        CreatedCustomerAccount createdAccount =
                new CreatedCustomerAccount(
                        10L,
                        AccountStatus.ACTIVE
                );

        RuntimeException consumeFailure =
                new RuntimeException("Consume failed");

        when(pendingService.claimVerification(
                NORMALIZED_EMAIL,
                RAW_OTP
        )).thenReturn(claimed);

        when(accountService.createAccount(claimed))
                .thenReturn(createdAccount);

        doThrow(consumeFailure)
                .when(pendingService)
                .consume(claimed);

        // Act
        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> service.verifyOtp(request)
        );

        // Assert
        assertSame(consumeFailure, thrown);

        verify(pendingService, never())
                .releaseVerification(any());
    }

    @Test
    void resendOtp_whenRotationSucceeds_sendsNewOtpAndReturnsResponse() {
        // Arrange
        CustomerResendRegistrationOtpRequest request =
                resendOtpRequest();

        CustomerPendingRegistration updated =
                pendingRegistration()
                        .withNewOtp(
                                "new-encoded-otp",
                                Instant.parse(
                                        "2030-01-01T00:01:00Z"
                                )
                        );

        RegistrationOtpRotationResult rotationResult =
                new RegistrationOtpRotationResult(
                        updated,
                        RAW_OTP
                );

        CustomerRegistrationOtpResponse expectedResponse =
                registrationResponse();

        when(pendingService.rotateOtp(NORMALIZED_EMAIL))
                .thenReturn(rotationResult);

        when(mapper.toResponse(updated))
                .thenReturn(expectedResponse);

        // Act
        CustomerRegistrationOtpResponse actualResponse =
                service.resendOtp(request, LOCALE);

        // Assert
        assertSame(expectedResponse, actualResponse);

        verify(emailService).sendRegistrationOtp(
                NORMALIZED_EMAIL,
                RAW_OTP,
                LOCALE
        );

        verify(mapper).toResponse(updated);
    }

    @Test
    void resendOtp_whenEmailFails_doesNotRollbackRotatedOtp() {
        // Arrange
        CustomerResendRegistrationOtpRequest request =
                resendOtpRequest();

        CustomerPendingRegistration updated =
                pendingRegistration()
                        .withNewOtp(
                                "new-encoded-otp",
                                Instant.parse(
                                        "2030-01-01T00:01:00Z"
                                )
                        );

        RegistrationOtpRotationResult rotationResult =
                new RegistrationOtpRotationResult(
                        updated,
                        RAW_OTP
                );

        RuntimeException emailFailure =
                new RuntimeException("Email failed");

        when(pendingService.rotateOtp(NORMALIZED_EMAIL))
                .thenReturn(rotationResult);

        doThrow(emailFailure)
                .when(emailService)
                .sendRegistrationOtp(
                        NORMALIZED_EMAIL,
                        RAW_OTP,
                        LOCALE
                );

        // Act
        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> service.resendOtp(request, LOCALE)
        );

        // Assert
        assertSame(emailFailure, thrown);

        verify(pendingService, never())
                .releaseVerification(any());

        verify(pendingService, never())
                .removeCreated(any());

        verify(pendingService, never())
                .consume(any());

        verifyNoInteractions(mapper);
    }

    private CustomerRegisterRequest registrationRequest() {
        return new CustomerRegisterRequest(
                " Customer@Example.com ",
                " 0901234567 ",
                " customer-name ",
                RAW_PASSWORD
        );
    }

    private CustomerVerifyRegistrationOtpRequest verifyOtpRequest() {
        return new CustomerVerifyRegistrationOtpRequest(
                " CUSTOMER@EXAMPLE.COM ",
                RAW_OTP
        );
    }

    private CustomerResendRegistrationOtpRequest resendOtpRequest() {
        return new CustomerResendRegistrationOtpRequest(
                " CUSTOMER@EXAMPLE.COM "
        );
    }

    private CustomerPendingRegistration pendingRegistration() {
        return CustomerPendingRegistration.start(
                NORMALIZED_EMAIL,
                new CustomerRegistrationData(
                        NORMALIZED_PHONE_NUMBER,
                        NORMALIZED_USERNAME,
                        ENCODED_PASSWORD
                ),
                ENCODED_OTP,
                Instant.parse("2030-01-01T00:00:00Z")
        );
    }

    private CustomerPendingRegistration claimedRegistration() {
        return pendingRegistration().beginVerification();
    }

    private CustomerRegistrationOtpResponse registrationResponse() {
        return new CustomerRegistrationOtpResponse(
                NORMALIZED_EMAIL,
                180,
                60,
                600
        );
    }
}