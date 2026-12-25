package com.project.delivery.customer.internal.service;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.model.RedisCompareAndDeleteResult;
import com.project.delivery.core.model.RedisCompareAndSetResult;
import com.project.delivery.core.security.SecureTokenGenerator;
import com.project.delivery.core.service.RedisService;
import com.project.delivery.customer.internal.constant.CustomerRegistrationErrorCode;
import com.project.delivery.customer.internal.model.CustomerPendingRegistration;
import com.project.delivery.customer.internal.model.CustomerRegistrationData;
import com.project.delivery.customer.internal.model.CustomerRegistrationVerificationState;
import com.project.delivery.customer.internal.model.CustomerRegistrationVerificationStatus;
import com.project.delivery.customer.internal.model.PendingRegistrationWriteResult;
import com.project.delivery.customer.internal.model.RegistrationOtpRotationResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static com.project.delivery.core.constant.BaseConstant.REGISTER_CAS_MAX_ATTEMPTS;
import static com.project.delivery.core.constant.BaseConstant.REGISTER_MAX_ATTEMPT;
import static com.project.delivery.core.constant.BaseConstant.REGISTER_MAX_RESEND;
import static com.project.delivery.core.constant.BaseConstant.REGISTER_SESSION_TTL;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit test vòng đời pending registration của Customer.
 *
 * Kiểm tra tạo/cập nhật pending, claim verify OTP, rotate OTP,
 * retry CAS và cleanup/release bằng compare-and-set/delete.
 *
 * Redis, password encoder và secure token generator được mock.
 */

@ExtendWith(MockitoExtension.class)
class CustomerPendingRegistrationServiceTest {

    private static final String EMAIL =
            "customer@example.com";
    private static final String OTHER_EMAIL =
            "other@example.com";

    private static final String KEY =
            "registration:customer:" + EMAIL;

    private static final String RAW_OTP =
            "123456";
    private static final String SUBMITTED_OTP =
            "123456";
    private static final String ENCODED_OTP =
            "encoded-otp";
    private static final String NEW_ENCODED_OTP =
            "new-encoded-otp";

    private static final String PHONE_NUMBER =
            "0901234567";
    private static final String USERNAME =
            "customer-name";
    private static final String PASSWORD_HASH =
            "encoded-password";

    @Mock
    private RedisService redisService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private SecureTokenGenerator secureTokenGenerator;

    @InjectMocks
    private CustomerPendingRegistrationService service;

    // createOrUpdate

    @Test
    void createOrUpdate_whenPendingDoesNotExist_createsNewPending() {
        // Arrange
        CustomerRegistrationData latestData = registrationData();

        when(redisService.get(
                KEY,
                CustomerPendingRegistration.class
        )).thenReturn(Optional.empty());

        when(secureTokenGenerator.generateSixDigitOtp())
                .thenReturn(RAW_OTP);

        when(passwordEncoder.encode(RAW_OTP))
                .thenReturn(ENCODED_OTP);

        when(redisService.setIfAbsent(
                eq(KEY),
                any(CustomerPendingRegistration.class),
                eq(REGISTER_SESSION_TTL)
        )).thenReturn(true);

        // Act
        PendingRegistrationWriteResult result =
                service.createOrUpdate(
                        EMAIL,
                        latestData
                );

        // Assert
        ArgumentCaptor<CustomerPendingRegistration> pendingCaptor =
                ArgumentCaptor.forClass(
                        CustomerPendingRegistration.class
                );

        verify(redisService).setIfAbsent(
                eq(KEY),
                pendingCaptor.capture(),
                eq(REGISTER_SESSION_TTL)
        );

        CustomerPendingRegistration storedPending =
                pendingCaptor.getValue();

        assertAll(
                () -> assertTrue(result.created()),
                () -> assertEquals(RAW_OTP, result.rawOtp()),
                () -> assertSame(
                        storedPending,
                        result.pending()
                ),
                () -> assertEquals(
                        EMAIL,
                        storedPending.normalizedEmail()
                ),
                () -> assertEquals(
                        latestData,
                        storedPending.registrationData()
                ),
                () -> assertEquals(
                        ENCODED_OTP,
                        storedPending.verificationState().otpHash()
                ),
                () -> assertEquals(
                        CustomerRegistrationVerificationStatus.PENDING,
                        storedPending.verificationState().status()
                )
        );

        verify(secureTokenGenerator).generateSixDigitOtp();
        verify(passwordEncoder).encode(RAW_OTP);
    }

    @Test
    void createOrUpdate_whenPendingExists_updatesOnlyRegistrationData() {
        // Arrange
        CustomerPendingRegistration expected =
                activePending();

        CustomerRegistrationData latestData =
                new CustomerRegistrationData(
                        "0999999999",
                        "new-username",
                        "new-password-hash"
                );

        when(redisService.get(
                KEY,
                CustomerPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        when(redisService.compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                any(CustomerPendingRegistration.class)
        )).thenReturn(RedisCompareAndSetResult.UPDATED);

        // Act
        PendingRegistrationWriteResult result =
                service.createOrUpdate(
                        EMAIL,
                        latestData
                );

        // Assert
        ArgumentCaptor<CustomerPendingRegistration> updatedCaptor =
                ArgumentCaptor.forClass(
                        CustomerPendingRegistration.class
                );

        verify(redisService).compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                updatedCaptor.capture()
        );

        CustomerPendingRegistration updated =
                updatedCaptor.getValue();

        assertAll(
                () -> assertFalse(result.created()),
                () -> assertNull(result.rawOtp()),
                () -> assertSame(updated, result.pending()),
                () -> assertEquals(
                        latestData,
                        updated.registrationData()
                ),
                () -> assertEquals(
                        expected.verificationState(),
                        updated.verificationState()
                )
        );

        verifyNoInteractions(
                secureTokenGenerator,
                passwordEncoder
        );

        verify(redisService, never()).setIfAbsent(
                any(),
                any(),
                any()
        );
    }

    @Test
    void createOrUpdate_whenExpiredPendingExists_deletesItAndCreatesNewPending() {
        // Arrange
        CustomerPendingRegistration expired =
                registrationExpiredPending();

        when(redisService.get(
                KEY,
                CustomerPendingRegistration.class
        )).thenReturn(Optional.of(expired))
                .thenReturn(Optional.empty());

        when(redisService.compareAndDelete(KEY, expired))
                .thenReturn(RedisCompareAndDeleteResult.DELETED);

        when(secureTokenGenerator.generateSixDigitOtp())
                .thenReturn(RAW_OTP);

        when(passwordEncoder.encode(RAW_OTP))
                .thenReturn(ENCODED_OTP);

        when(redisService.setIfAbsent(
                eq(KEY),
                any(CustomerPendingRegistration.class),
                eq(REGISTER_SESSION_TTL)
        )).thenReturn(true);

        // Act
        PendingRegistrationWriteResult result =
                service.createOrUpdate(
                        EMAIL,
                        registrationData()
                );

        // Assert
        assertTrue(result.created());

        verify(redisService).compareAndDelete(
                KEY,
                expired
        );

        verify(redisService, times(2)).get(
                KEY,
                CustomerPendingRegistration.class
        );
    }

    @Test
    void createOrUpdate_whenCasAlwaysMismatches_throwsAfterRetryLimit() {
        // Arrange
        CustomerPendingRegistration expected =
                activePending();

        when(redisService.get(
                KEY,
                CustomerPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        when(redisService.compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                any(CustomerPendingRegistration.class)
        )).thenReturn(RedisCompareAndSetResult.MISMATCH);

        // Act + Assert
        assertThrows(
                IllegalStateException.class,
                () -> service.createOrUpdate(
                        EMAIL,
                        registrationData()
                )
        );

        verify(redisService, times(REGISTER_CAS_MAX_ATTEMPTS))
                .get(
                        KEY,
                        CustomerPendingRegistration.class
                );

        verify(redisService, times(REGISTER_CAS_MAX_ATTEMPTS))
                .compareAndSetKeepTtl(
                        eq(KEY),
                        eq(expected),
                        any(CustomerPendingRegistration.class)
                );
    }

    @Test
    void createOrUpdate_whenPendingIdentityDoesNotMatch_throwsException() {
        // Arrange
        CustomerPendingRegistration wrongIdentity =
                CustomerPendingRegistration.start(
                        OTHER_EMAIL,
                        registrationData(),
                        ENCODED_OTP,
                        Instant.now()
                );

        when(redisService.get(
                KEY,
                CustomerPendingRegistration.class
        )).thenReturn(Optional.of(wrongIdentity));

        // Act + Assert
        assertThrows(
                IllegalStateException.class,
                () -> service.createOrUpdate(
                        EMAIL,
                        registrationData()
                )
        );

        verify(redisService, never()).compareAndSetKeepTtl(
                any(),
                any(),
                any()
        );
    }

    // claimVerification

    @Test
    void claimVerification_whenPendingDoesNotExist_throwsOtpExpired() {
        // Arrange
        when(redisService.get(
                KEY,
                CustomerPendingRegistration.class
        )).thenReturn(Optional.empty());

        // Act + Assert
        assertBusinessException(
                CustomerRegistrationErrorCode.OTP_EXPIRED,
                () -> service.claimVerification(
                        EMAIL,
                        SUBMITTED_OTP
                )
        );

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void claimVerification_whenOtpMatches_claimsPending() {
        // Arrange
        CustomerPendingRegistration expected =
                activePending();

        when(redisService.get(
                KEY,
                CustomerPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        when(passwordEncoder.matches(
                SUBMITTED_OTP,
                ENCODED_OTP
        )).thenReturn(true);

        when(redisService.compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                any(CustomerPendingRegistration.class)
        )).thenReturn(RedisCompareAndSetResult.UPDATED);

        // Act
        CustomerPendingRegistration claimed =
                service.claimVerification(
                        EMAIL,
                        SUBMITTED_OTP
                );

        // Assert
        ArgumentCaptor<CustomerPendingRegistration> claimedCaptor =
                ArgumentCaptor.forClass(
                        CustomerPendingRegistration.class
                );

        verify(redisService).compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                claimedCaptor.capture()
        );

        CustomerPendingRegistration persistedClaim =
                claimedCaptor.getValue();

        assertAll(
                () -> assertSame(
                        persistedClaim,
                        claimed
                ),
                () -> assertEquals(
                        CustomerRegistrationVerificationStatus.VERIFYING,
                        claimed.verificationState().status()
                ),
                () -> assertEquals(
                        expected.verificationState().attemptCount(),
                        claimed.verificationState().attemptCount()
                ),
                () -> assertEquals(
                        expected.verificationState().otpHash(),
                        claimed.verificationState().otpHash()
                )
        );
    }

    @Test
    void claimVerification_whenOtpIsWrong_persistsAttemptThenThrowsOtpInvalid() {
        // Arrange
        CustomerPendingRegistration expected =
                activePending();

        when(redisService.get(
                KEY,
                CustomerPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        when(passwordEncoder.matches(
                SUBMITTED_OTP,
                ENCODED_OTP
        )).thenReturn(false);

        when(redisService.compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                any(CustomerPendingRegistration.class)
        )).thenReturn(RedisCompareAndSetResult.UPDATED);

        // Act + Assert
        assertBusinessException(
                CustomerRegistrationErrorCode.OTP_INVALID,
                () -> service.claimVerification(
                        EMAIL,
                        SUBMITTED_OTP
                )
        );

        ArgumentCaptor<CustomerPendingRegistration> updatedCaptor =
                ArgumentCaptor.forClass(
                        CustomerPendingRegistration.class
                );

        verify(redisService).compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                updatedCaptor.capture()
        );

        CustomerPendingRegistration updated =
                updatedCaptor.getValue();

        assertAll(
                () -> assertEquals(
                        expected.verificationState().attemptCount() + 1,
                        updated.verificationState().attemptCount()
                ),
                () -> assertEquals(
                        CustomerRegistrationVerificationStatus.PENDING,
                        updated.verificationState().status()
                )
        );
    }

    @Test
    void claimVerification_whenOtpIsExpired_throwsOtpExpired() {
        // Arrange
        CustomerPendingRegistration expected =
                otpExpiredPending();

        when(redisService.get(
                KEY,
                CustomerPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        // Act + Assert
        assertBusinessException(
                CustomerRegistrationErrorCode.OTP_EXPIRED,
                () -> service.claimVerification(
                        EMAIL,
                        SUBMITTED_OTP
                )
        );

        verifyNoInteractions(passwordEncoder);

        verify(redisService, never()).compareAndSetKeepTtl(
                any(),
                any(),
                any()
        );
    }

    @Test
    void claimVerification_whenMaxAttemptsReached_throwsOtpBlocked() {
        // Arrange
        CustomerPendingRegistration expected =
                maxAttemptPending();

        when(redisService.get(
                KEY,
                CustomerPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        // Act + Assert
        assertBusinessException(
                CustomerRegistrationErrorCode.OTP_BLOCKED,
                () -> service.claimVerification(
                        EMAIL,
                        SUBMITTED_OTP
                )
        );

        verifyNoInteractions(passwordEncoder);

        verify(redisService, never()).compareAndSetKeepTtl(
                any(),
                any(),
                any()
        );
    }

    @Test
    void claimVerification_whenVerificationIsAlreadyInProgress_throwsConflict() {
        // Arrange
        CustomerPendingRegistration expected =
                activePending().beginVerification();

        when(redisService.get(
                KEY,
                CustomerPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        // Act
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.claimVerification(
                        EMAIL,
                        SUBMITTED_OTP
                )
        );

        // Assert
        assertAll(
                () -> assertEquals(
                        CustomerRegistrationErrorCode
                                .VERIFICATION_IN_PROGRESS,
                        exception.getCode()
                ),
                () -> assertEquals(
                        HttpStatus.CONFLICT,
                        exception.getHttpStatus()
                )
        );

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void claimVerification_whenRegistrationExpired_deletesPendingAndThrowsSessionExpired() {
        // Arrange
        CustomerPendingRegistration expected =
                registrationExpiredPending();

        when(redisService.get(
                KEY,
                CustomerPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        when(redisService.compareAndDelete(KEY, expected))
                .thenReturn(RedisCompareAndDeleteResult.DELETED);

        // Act + Assert
        assertBusinessException(
                CustomerRegistrationErrorCode.SESSION_EXPIRED,
                () -> service.claimVerification(
                        EMAIL,
                        SUBMITTED_OTP
                )
        );

        verify(redisService).compareAndDelete(
                KEY,
                expected
        );

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void claimVerification_whenCasReturnsNotFound_throwsOtpExpired() {
        // Arrange
        CustomerPendingRegistration expected =
                activePending();

        when(redisService.get(
                KEY,
                CustomerPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        when(passwordEncoder.matches(
                SUBMITTED_OTP,
                ENCODED_OTP
        )).thenReturn(true);

        when(redisService.compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                any(CustomerPendingRegistration.class)
        )).thenReturn(RedisCompareAndSetResult.NOT_FOUND);

        // Act + Assert
        assertBusinessException(
                CustomerRegistrationErrorCode.OTP_EXPIRED,
                () -> service.claimVerification(
                        EMAIL,
                        SUBMITTED_OTP
                )
        );
    }

    @Test
    void claimVerification_whenCasAlwaysMismatches_throwsAfterRetryLimit() {
        // Arrange
        CustomerPendingRegistration expected =
                activePending();

        when(redisService.get(
                KEY,
                CustomerPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        when(passwordEncoder.matches(
                SUBMITTED_OTP,
                ENCODED_OTP
        )).thenReturn(true);

        when(redisService.compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                any(CustomerPendingRegistration.class)
        )).thenReturn(RedisCompareAndSetResult.MISMATCH);

        // Act + Assert
        assertThrows(
                IllegalStateException.class,
                () -> service.claimVerification(
                        EMAIL,
                        SUBMITTED_OTP
                )
        );

        verify(redisService, times(REGISTER_CAS_MAX_ATTEMPTS))
                .compareAndSetKeepTtl(
                        eq(KEY),
                        eq(expected),
                        any(CustomerPendingRegistration.class)
                );
    }

    // rotateOtp

    @Test
    void rotateOtp_whenResendIsAvailable_rotatesAndReturnsRawOtp() {
        // Arrange
        CustomerPendingRegistration expected =
                resendAvailablePending(1);

        when(redisService.get(
                KEY,
                CustomerPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        when(secureTokenGenerator.generateSixDigitOtp())
                .thenReturn(RAW_OTP);

        when(passwordEncoder.encode(RAW_OTP))
                .thenReturn(NEW_ENCODED_OTP);

        when(redisService.compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                any(CustomerPendingRegistration.class)
        )).thenReturn(RedisCompareAndSetResult.UPDATED);

        // Act
        RegistrationOtpRotationResult result =
                service.rotateOtp(EMAIL);

        // Assert
        ArgumentCaptor<CustomerPendingRegistration> updatedCaptor =
                ArgumentCaptor.forClass(
                        CustomerPendingRegistration.class
                );

        verify(redisService).compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                updatedCaptor.capture()
        );

        CustomerPendingRegistration updated =
                updatedCaptor.getValue();

        assertAll(
                () -> assertSame(updated, result.pending()),
                () -> assertEquals(RAW_OTP, result.rawOtp()),
                () -> assertEquals(
                        NEW_ENCODED_OTP,
                        updated.verificationState().otpHash()
                ),
                () -> assertEquals(
                        expected.verificationState().resendCount() + 1,
                        updated.verificationState().resendCount()
                ),
                () -> assertEquals(
                        expected.verificationState().attemptCount(),
                        updated.verificationState().attemptCount()
                ),
                () -> assertEquals(
                        expected.verificationState()
                                .registrationExpiredAt(),
                        updated.verificationState()
                                .registrationExpiredAt()
                )
        );
    }

    @Test
    void rotateOtp_whenCooldownHasNotFinished_throwsNotAvailable() {
        // Arrange
        CustomerPendingRegistration expected =
                activePending();

        when(redisService.get(
                KEY,
                CustomerPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        // Act + Assert
        assertBusinessException(
                CustomerRegistrationErrorCode
                        .OTP_RESEND_NOT_AVAILABLE,
                () -> service.rotateOtp(EMAIL)
        );

        verifyNoInteractions(
                secureTokenGenerator,
                passwordEncoder
        );
    }

    @Test
    void rotateOtp_whenMaxResendReached_throwsResendExceeded() {
        // Arrange
        CustomerPendingRegistration expected =
                resendAvailablePending(REGISTER_MAX_RESEND);

        when(redisService.get(
                KEY,
                CustomerPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        // Act + Assert
        assertBusinessException(
                CustomerRegistrationErrorCode
                        .OTP_RESEND_EXCEEDED,
                () -> service.rotateOtp(EMAIL)
        );

        verifyNoInteractions(
                secureTokenGenerator,
                passwordEncoder
        );
    }

    @Test
    void rotateOtp_whenRegistrationExpired_deletesPendingAndThrowsSessionExpired() {
        // Arrange
        CustomerPendingRegistration expected =
                registrationExpiredPending();

        when(redisService.get(
                KEY,
                CustomerPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        when(redisService.compareAndDelete(KEY, expected))
                .thenReturn(RedisCompareAndDeleteResult.DELETED);

        // Act + Assert
        assertBusinessException(
                CustomerRegistrationErrorCode.SESSION_EXPIRED,
                () -> service.rotateOtp(EMAIL)
        );

        verify(redisService).compareAndDelete(
                KEY,
                expected
        );

        verifyNoInteractions(
                secureTokenGenerator,
                passwordEncoder
        );
    }

    @Test
    void rotateOtp_whenCasReturnsNotFound_throwsOtpExpired() {
        // Arrange
        CustomerPendingRegistration expected =
                resendAvailablePending(0);

        when(redisService.get(
                KEY,
                CustomerPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        when(secureTokenGenerator.generateSixDigitOtp())
                .thenReturn(RAW_OTP);

        when(passwordEncoder.encode(RAW_OTP))
                .thenReturn(NEW_ENCODED_OTP);

        when(redisService.compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                any(CustomerPendingRegistration.class)
        )).thenReturn(RedisCompareAndSetResult.NOT_FOUND);

        // Act + Assert
        assertBusinessException(
                CustomerRegistrationErrorCode.OTP_EXPIRED,
                () -> service.rotateOtp(EMAIL)
        );
    }

    @Test
    void rotateOtp_whenCasAlwaysMismatches_throwsAfterRetryLimit() {
        // Arrange
        CustomerPendingRegistration expected =
                resendAvailablePending(0);

        when(redisService.get(
                KEY,
                CustomerPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        when(secureTokenGenerator.generateSixDigitOtp())
                .thenReturn(RAW_OTP);

        when(passwordEncoder.encode(RAW_OTP))
                .thenReturn(NEW_ENCODED_OTP);

        when(redisService.compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                any(CustomerPendingRegistration.class)
        )).thenReturn(RedisCompareAndSetResult.MISMATCH);

        // Act + Assert
        assertThrows(
                IllegalStateException.class,
                () -> service.rotateOtp(EMAIL)
        );

        verify(redisService, times(REGISTER_CAS_MAX_ATTEMPTS))
                .compareAndSetKeepTtl(
                        eq(KEY),
                        eq(expected),
                        any(CustomerPendingRegistration.class)
                );
    }

    // release / consume / remove

    @Test
    void releaseVerification_whenCasUpdates_restoresPendingState() {
        // Arrange
        CustomerPendingRegistration claimed =
                activePending().beginVerification();

        when(redisService.compareAndSetKeepTtl(
                eq(KEY),
                eq(claimed),
                any(CustomerPendingRegistration.class)
        )).thenReturn(RedisCompareAndSetResult.UPDATED);

        // Act
        service.releaseVerification(claimed);

        // Assert
        ArgumentCaptor<CustomerPendingRegistration> restoredCaptor =
                ArgumentCaptor.forClass(
                        CustomerPendingRegistration.class
                );

        verify(redisService).compareAndSetKeepTtl(
                eq(KEY),
                eq(claimed),
                restoredCaptor.capture()
        );

        CustomerPendingRegistration restored =
                restoredCaptor.getValue();

        assertAll(
                () -> assertEquals(
                        CustomerRegistrationVerificationStatus.PENDING,
                        restored.verificationState().status()
                ),
                () -> assertEquals(
                        claimed.verificationState().otpHash(),
                        restored.verificationState().otpHash()
                ),
                () -> assertEquals(
                        claimed.verificationState().attemptCount(),
                        restored.verificationState().attemptCount()
                )
        );
    }

    @Test
    void releaseVerification_whenRedisStateChanged_doesNotOverwriteOrThrow() {
        // Arrange
        CustomerPendingRegistration claimed =
                activePending().beginVerification();

        when(redisService.compareAndSetKeepTtl(
                eq(KEY),
                eq(claimed),
                any(CustomerPendingRegistration.class)
        )).thenReturn(RedisCompareAndSetResult.MISMATCH);

        // Act + Assert
        assertDoesNotThrow(
                () -> service.releaseVerification(claimed)
        );
    }

    @Test
    void consume_deletesOnlyClaimedSnapshot() {
        // Arrange
        CustomerPendingRegistration claimed =
                activePending().beginVerification();

        when(redisService.compareAndDelete(KEY, claimed))
                .thenReturn(RedisCompareAndDeleteResult.DELETED);

        // Act
        service.consume(claimed);

        // Assert
        verify(redisService).compareAndDelete(
                KEY,
                claimed
        );
    }

    @Test
    void consume_whenRedisStateChanged_doesNotThrow() {
        // Arrange
        CustomerPendingRegistration claimed =
                activePending().beginVerification();

        when(redisService.compareAndDelete(KEY, claimed))
                .thenReturn(RedisCompareAndDeleteResult.MISMATCH);

        // Act + Assert
        assertDoesNotThrow(
                () -> service.consume(claimed)
        );
    }

    @Test
    void removeCreated_deletesOnlyCreatedSnapshot() {
        // Arrange
        CustomerPendingRegistration created =
                activePending();

        when(redisService.compareAndDelete(KEY, created))
                .thenReturn(RedisCompareAndDeleteResult.DELETED);

        // Act
        service.removeCreated(created);

        // Assert
        verify(redisService).compareAndDelete(
                KEY,
                created
        );
    }

    @Test
    void removeCreated_whenRedisStateChanged_doesNotThrow() {
        // Arrange
        CustomerPendingRegistration created =
                activePending();

        when(redisService.compareAndDelete(KEY, created))
                .thenReturn(RedisCompareAndDeleteResult.MISMATCH);

        // Act + Assert
        assertDoesNotThrow(
                () -> service.removeCreated(created)
        );
    }

    // fixtures

    private CustomerRegistrationData registrationData() {
        return new CustomerRegistrationData(
                PHONE_NUMBER,
                USERNAME,
                PASSWORD_HASH
        );
    }

    private CustomerPendingRegistration activePending() {
        return CustomerPendingRegistration.start(
                EMAIL,
                registrationData(),
                ENCODED_OTP,
                Instant.now()
        );
    }

    private CustomerPendingRegistration otpExpiredPending() {
        Instant now = Instant.now();

        CustomerRegistrationVerificationState state =
                new CustomerRegistrationVerificationState(
                        ENCODED_OTP,
                        0,
                        0,
                        now.minusSeconds(1),
                        now.minusSeconds(1),
                        now.plusSeconds(300),
                        CustomerRegistrationVerificationStatus.PENDING
                );

        return pendingWithState(state);
    }

    private CustomerPendingRegistration registrationExpiredPending() {
        Instant now = Instant.now();

        CustomerRegistrationVerificationState state =
                new CustomerRegistrationVerificationState(
                        ENCODED_OTP,
                        0,
                        0,
                        now.minusSeconds(120),
                        now.minusSeconds(120),
                        now.minusSeconds(1),
                        CustomerRegistrationVerificationStatus.PENDING
                );

        return pendingWithState(state);
    }

    private CustomerPendingRegistration maxAttemptPending() {
        Instant now = Instant.now();

        CustomerRegistrationVerificationState state =
                new CustomerRegistrationVerificationState(
                        ENCODED_OTP,
                        REGISTER_MAX_ATTEMPT,
                        0,
                        now.plusSeconds(120),
                        now.minusSeconds(1),
                        now.plusSeconds(300),
                        CustomerRegistrationVerificationStatus.PENDING
                );

        return pendingWithState(state);
    }

    private CustomerPendingRegistration resendAvailablePending(
            int resendCount
    ) {
        Instant now = Instant.now();

        CustomerRegistrationVerificationState state =
                new CustomerRegistrationVerificationState(
                        ENCODED_OTP,
                        0,
                        resendCount,
                        now.plusSeconds(120),
                        now.minusSeconds(1),
                        now.plusSeconds(300),
                        CustomerRegistrationVerificationStatus.PENDING
                );

        return pendingWithState(state);
    }

    private CustomerPendingRegistration pendingWithState(
            CustomerRegistrationVerificationState state
    ) {
        return new CustomerPendingRegistration(
                AccountType.CUSTOMER,
                CustomerPendingRegistrationServiceTest.EMAIL,
                registrationData(),
                state
        );
    }

    private void assertBusinessException(
            String expectedCode,
            Executable executable
    ) {
        BusinessException exception = assertThrows(
                BusinessException.class,
                executable
        );

        assertEquals(
                expectedCode,
                exception.getCode()
        );

    }
}
