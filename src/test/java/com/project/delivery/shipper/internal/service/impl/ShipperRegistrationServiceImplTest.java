package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.dto.request.ShipperRegisterRequest;
import com.project.delivery.shipper.api.dto.request.ResendOtpRequest;
import com.project.delivery.shipper.api.dto.request.VerifyOtpRequest;
import com.project.delivery.shipper.api.dto.response.RegisterOtpResponse;
import com.project.delivery.shipper.internal.mapper.ShipperRegistrationOtpMapper;
import com.project.delivery.shipper.internal.model.CreatedShipperAccount;
import com.project.delivery.shipper.internal.model.ShipperPendingRegistration;
import com.project.delivery.shipper.internal.model.ShipperRegistrationData;
import com.project.delivery.shipper.internal.model.PendingRegistrationWriteResult;
import com.project.delivery.shipper.internal.model.RegistrationOtpRotationResult;
import com.project.delivery.shipper.internal.service.ShipperPendingRegistrationService;
import com.project.delivery.shipper.internal.service.ShipperRegistrationAccountTransactionalService;
import com.project.delivery.shipper.internal.service.ShipperRegistrationOtpEmailService;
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
 * Unit test cho luồng điều phối đăng ký Shipper.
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
class ShipperRegistrationServiceImplTest {

    private static final String NORMALIZED_EMAIL =
            "shipper@example.com";
    private static final String NORMALIZED_PHONE_NUMBER =
            "0901234567";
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
    private ShipperRegistrationAccountTransactionalService
            accountService;

    @Mock
    private ShipperPendingRegistrationService pendingService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private ShipperRegistrationOtpEmailService emailService;

    @Mock
    private ShipperRegistrationOtpMapper mapper;

    @InjectMocks
    private ShipperRegistrationServiceImpl service;

    @Test
    void register_whenPendingIsCreated_sendsOtpAndReturnsResponse() {
        // Arrange
        ShipperRegisterRequest request = registrationRequest();
        ShipperPendingRegistration pending = pendingRegistration();

        PendingRegistrationWriteResult writeResult =
                PendingRegistrationWriteResult.created(
                        pending,
                        RAW_OTP
                );

        RegisterOtpResponse expectedResponse =
                registrationResponse();

        when(passwordEncoder.encode(RAW_PASSWORD))
                .thenReturn(ENCODED_PASSWORD);

        when(pendingService.createOrUpdate(
                eq(NORMALIZED_EMAIL),
                any(ShipperRegistrationData.class)
        )).thenReturn(writeResult);

        when(mapper.toResponse(pending))
                .thenReturn(expectedResponse);

        // Act
        RegisterOtpResponse actualResponse =
                service.register(request, LOCALE);

        // Assert
        verify(accountService).rejectIfShipperExists(
                NORMALIZED_EMAIL,
                NORMALIZED_PHONE_NUMBER
        );

        verify(passwordEncoder).encode(RAW_PASSWORD);

        ArgumentCaptor<ShipperRegistrationData> dataCaptor =
                ArgumentCaptor.forClass(
                        ShipperRegistrationData.class
                );

        verify(pendingService).createOrUpdate(
                eq(NORMALIZED_EMAIL),
                dataCaptor.capture()
        );

        ShipperRegistrationData capturedData =
                dataCaptor.getValue();

        assertAll(
                () -> assertEquals(
                        NORMALIZED_PHONE_NUMBER,
                        capturedData.phoneNumber()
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
        ShipperRegisterRequest request = registrationRequest();
        ShipperPendingRegistration pending = pendingRegistration();

        PendingRegistrationWriteResult writeResult =
                PendingRegistrationWriteResult.updated(pending);

        RegisterOtpResponse expectedResponse =
                registrationResponse();

        when(passwordEncoder.encode(RAW_PASSWORD))
                .thenReturn(ENCODED_PASSWORD);

        when(pendingService.createOrUpdate(
                eq(NORMALIZED_EMAIL),
                any(ShipperRegistrationData.class)
        )).thenReturn(writeResult);

        when(mapper.toResponse(pending))
                .thenReturn(expectedResponse);

        // Act
        RegisterOtpResponse actualResponse =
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
        ShipperRegisterRequest request = registrationRequest();

        RuntimeException accountExistsFailure =
                new RuntimeException("Account already exists");

        doThrow(accountExistsFailure)
                .when(accountService)
                .rejectIfShipperExists(
                        NORMALIZED_EMAIL,
                        NORMALIZED_PHONE_NUMBER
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
        ShipperRegisterRequest request = registrationRequest();
        ShipperPendingRegistration pending = pendingRegistration();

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
                any(ShipperRegistrationData.class)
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
        ShipperRegisterRequest request = registrationRequest();
        ShipperPendingRegistration pending = pendingRegistration();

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
                any(ShipperRegistrationData.class)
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
        VerifyOtpRequest request =
                verifyOtpRequest();

        ShipperPendingRegistration claimed =
                claimedRegistration();

        CreatedShipperAccount createdAccount =
                new CreatedShipperAccount(
                        10L,
                        ShipperAccessStatus.ACTIVE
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
        VerifyOtpRequest request =
                verifyOtpRequest();

        ShipperPendingRegistration claimed =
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
        VerifyOtpRequest request =
                verifyOtpRequest();

        ShipperPendingRegistration claimed =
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
        VerifyOtpRequest request =
                verifyOtpRequest();

        ShipperPendingRegistration claimed =
                claimedRegistration();

        CreatedShipperAccount createdAccount =
                new CreatedShipperAccount(
                        10L,
                        ShipperAccessStatus.ACTIVE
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
        ResendOtpRequest request =
                resendOtpRequest();

        ShipperPendingRegistration updated =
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

        RegisterOtpResponse expectedResponse =
                registrationResponse();

        when(pendingService.rotateOtp(NORMALIZED_EMAIL))
                .thenReturn(rotationResult);

        when(mapper.toResponse(updated))
                .thenReturn(expectedResponse);

        // Act
        RegisterOtpResponse actualResponse =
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
        ResendOtpRequest request =
                resendOtpRequest();

        ShipperPendingRegistration updated =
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

    private ShipperRegisterRequest registrationRequest() {
        return new ShipperRegisterRequest(
                " 0901234567 ",
                " Shipper@Example.com ",
                RAW_PASSWORD
        );
    }

    private VerifyOtpRequest verifyOtpRequest() {
        return new VerifyOtpRequest(
                " SHIPPER@EXAMPLE.COM ",
                RAW_OTP
        );
    }

    private ResendOtpRequest resendOtpRequest() {
        return new ResendOtpRequest(
                " SHIPPER@EXAMPLE.COM "
        );
    }

    private ShipperPendingRegistration pendingRegistration() {
        return ShipperPendingRegistration.start(
                com.project.delivery.core.constant.AccountType.SHIPPER,
                NORMALIZED_EMAIL,
                new ShipperRegistrationData(
                        NORMALIZED_PHONE_NUMBER,
                        ENCODED_PASSWORD
                ),
                ENCODED_OTP,
                Instant.parse("2030-01-01T00:00:00Z")
        );
    }

    private ShipperPendingRegistration claimedRegistration() {
        return pendingRegistration().beginVerification();
    }

    private RegisterOtpResponse registrationResponse() {
        return new RegisterOtpResponse(
                NORMALIZED_EMAIL,
                180,
                60,
                600
        );
    }
}



