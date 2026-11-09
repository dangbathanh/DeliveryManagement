package com.project.delivery.shipper.internal.service;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.model.RedisCompareAndDeleteResult;
import com.project.delivery.core.model.RedisCompareAndSetResult;
import com.project.delivery.core.security.SecureTokenGenerator;
import com.project.delivery.core.service.RedisService;
import com.project.delivery.shipper.internal.constant.ShipperRegistrationErrorCode;
import com.project.delivery.shipper.internal.model.ShipperPendingRegistration;
import com.project.delivery.shipper.internal.model.ShipperRegistrationData;
import com.project.delivery.shipper.internal.model.ShipperRegistrationVerificationState;
import com.project.delivery.shipper.internal.model.ShipperRegistrationVerificationStatus;
import com.project.delivery.shipper.internal.model.PendingRegistrationWriteResult;
import com.project.delivery.shipper.internal.model.RegistrationOtpRotationResult;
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
 * Unit test vòng đời pending registration của Shipper.
 *
 * Kiểm tra tạo/cập nhật pending, claim verify OTP, rotate OTP,
 * retry CAS và cleanup/release bằng compare-and-set/delete.
 *
 * Redis, password encoder và secure token generator được mock.
 */

@ExtendWith(MockitoExtension.class)
class ShipperPendingRegistrationServiceTest {

    private static final String EMAIL =
            "shipper@example.com";
    private static final String OTHER_EMAIL =
            "other@example.com";

    private static final String KEY =
            "registration:shipper:" + EMAIL;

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
    private static final String PASSWORD_HASH =
            "encoded-password";

    @Mock
    private RedisService redisService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private SecureTokenGenerator secureTokenGenerator;

    @InjectMocks
    private ShipperPendingRegistrationService service;

    // createOrUpdate

    @Test
    void createOrUpdate_whenPendingDoesNotExist_createsNewPending() {
        // Arrange
        ShipperRegistrationData latestData = registrationData();

        when(redisService.get(
                KEY,
                ShipperPendingRegistration.class
        )).thenReturn(Optional.empty());

        when(secureTokenGenerator.generateSixDigitOtp())
                .thenReturn(RAW_OTP);

        when(passwordEncoder.encode(RAW_OTP))
                .thenReturn(ENCODED_OTP);

        when(redisService.setIfAbsent(
                eq(KEY),
                any(ShipperPendingRegistration.class),
                eq(REGISTER_SESSION_TTL)
        )).thenReturn(true);

        // Act
        PendingRegistrationWriteResult result =
                service.createOrUpdate(
                        EMAIL,
                        latestData
                );

        // Assert
        ArgumentCaptor<ShipperPendingRegistration> pendingCaptor =
                ArgumentCaptor.forClass(
                        ShipperPendingRegistration.class
                );

        verify(redisService).setIfAbsent(
                eq(KEY),
                pendingCaptor.capture(),
                eq(REGISTER_SESSION_TTL)
        );

        ShipperPendingRegistration storedPending =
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
                        ShipperRegistrationVerificationStatus.PENDING,
                        storedPending.verificationState().status()
                )
        );

        verify(secureTokenGenerator).generateSixDigitOtp();
        verify(passwordEncoder).encode(RAW_OTP);
    }

    @Test
    void createOrUpdate_whenPendingExists_updatesOnlyRegistrationData() {
        // Arrange
        ShipperPendingRegistration expected =
                activePending();

        ShipperRegistrationData latestData =
                new ShipperRegistrationData(
                        "0999999999",
                        "new-password-hash"
                );

        when(redisService.get(
                KEY,
                ShipperPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        when(redisService.compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                any(ShipperPendingRegistration.class)
        )).thenReturn(RedisCompareAndSetResult.UPDATED);

        // Act
        PendingRegistrationWriteResult result =
                service.createOrUpdate(
                        EMAIL,
                        latestData
                );

        // Assert
        ArgumentCaptor<ShipperPendingRegistration> updatedCaptor =
                ArgumentCaptor.forClass(
                        ShipperPendingRegistration.class
                );

        verify(redisService).compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                updatedCaptor.capture()
        );

        ShipperPendingRegistration updated =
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
        ShipperPendingRegistration expired =
                registrationExpiredPending();

        when(redisService.get(
                KEY,
                ShipperPendingRegistration.class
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
                any(ShipperPendingRegistration.class),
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
                ShipperPendingRegistration.class
        );
    }

    @Test
    void createOrUpdate_whenCasAlwaysMismatches_throwsAfterRetryLimit() {
        // Arrange
        ShipperPendingRegistration expected =
                activePending();

        when(redisService.get(
                KEY,
                ShipperPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        when(redisService.compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                any(ShipperPendingRegistration.class)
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
                        ShipperPendingRegistration.class
                );

        verify(redisService, times(REGISTER_CAS_MAX_ATTEMPTS))
                .compareAndSetKeepTtl(
                        eq(KEY),
                        eq(expected),
                        any(ShipperPendingRegistration.class)
                );
    }

    @Test
    void createOrUpdate_whenPendingIdentityDoesNotMatch_throwsException() {
        // Arrange
        ShipperPendingRegistration wrongIdentity =
                ShipperPendingRegistration.start(
                com.project.delivery.core.constant.AccountType.SHIPPER,
                OTHER_EMAIL,
                        registrationData(),
                        ENCODED_OTP,
                        Instant.now()
                );

        when(redisService.get(
                KEY,
                ShipperPendingRegistration.class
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
                ShipperPendingRegistration.class
        )).thenReturn(Optional.empty());

        // Act + Assert
        assertBusinessException(
                ShipperRegistrationErrorCode.OTP_EXPIRED,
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
        ShipperPendingRegistration expected =
                activePending();

        when(redisService.get(
                KEY,
                ShipperPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        when(passwordEncoder.matches(
                SUBMITTED_OTP,
                ENCODED_OTP
        )).thenReturn(true);

        when(redisService.compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                any(ShipperPendingRegistration.class)
        )).thenReturn(RedisCompareAndSetResult.UPDATED);

        // Act
        ShipperPendingRegistration claimed =
                service.claimVerification(
                        EMAIL,
                        SUBMITTED_OTP
                );

        // Assert
        ArgumentCaptor<ShipperPendingRegistration> claimedCaptor =
                ArgumentCaptor.forClass(
                        ShipperPendingRegistration.class
                );

        verify(redisService).compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                claimedCaptor.capture()
        );

        ShipperPendingRegistration persistedClaim =
                claimedCaptor.getValue();

        assertAll(
                () -> assertSame(
                        persistedClaim,
                        claimed
                ),
                () -> assertEquals(
                        ShipperRegistrationVerificationStatus.VERIFYING,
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
        ShipperPendingRegistration expected =
                activePending();

        when(redisService.get(
                KEY,
                ShipperPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        when(passwordEncoder.matches(
                SUBMITTED_OTP,
                ENCODED_OTP
        )).thenReturn(false);

        when(redisService.compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                any(ShipperPendingRegistration.class)
        )).thenReturn(RedisCompareAndSetResult.UPDATED);

        // Act + Assert
        assertBusinessException(
                ShipperRegistrationErrorCode.OTP_INVALID,
                () -> service.claimVerification(
                        EMAIL,
                        SUBMITTED_OTP
                )
        );

        ArgumentCaptor<ShipperPendingRegistration> updatedCaptor =
                ArgumentCaptor.forClass(
                        ShipperPendingRegistration.class
                );

        verify(redisService).compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                updatedCaptor.capture()
        );

        ShipperPendingRegistration updated =
                updatedCaptor.getValue();

        assertAll(
                () -> assertEquals(
                        expected.verificationState().attemptCount() + 1,
                        updated.verificationState().attemptCount()
                ),
                () -> assertEquals(
                        ShipperRegistrationVerificationStatus.PENDING,
                        updated.verificationState().status()
                )
        );
    }

    @Test
    void claimVerification_whenOtpIsExpired_throwsOtpExpired() {
        // Arrange
        ShipperPendingRegistration expected =
                otpExpiredPending();

        when(redisService.get(
                KEY,
                ShipperPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        // Act + Assert
        assertBusinessException(
                ShipperRegistrationErrorCode.OTP_EXPIRED,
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
        ShipperPendingRegistration expected =
                maxAttemptPending();

        when(redisService.get(
                KEY,
                ShipperPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        // Act + Assert
        assertBusinessException(
                ShipperRegistrationErrorCode.OTP_BLOCKED,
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
        ShipperPendingRegistration expected =
                activePending().beginVerification();

        when(redisService.get(
                KEY,
                ShipperPendingRegistration.class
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
                        ShipperRegistrationErrorCode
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
        ShipperPendingRegistration expected =
                registrationExpiredPending();

        when(redisService.get(
                KEY,
                ShipperPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        when(redisService.compareAndDelete(KEY, expected))
                .thenReturn(RedisCompareAndDeleteResult.DELETED);

        // Act + Assert
        assertBusinessException(
                ShipperRegistrationErrorCode.SESSION_EXPIRED,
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
        ShipperPendingRegistration expected =
                activePending();

        when(redisService.get(
                KEY,
                ShipperPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        when(passwordEncoder.matches(
                SUBMITTED_OTP,
                ENCODED_OTP
        )).thenReturn(true);

        when(redisService.compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                any(ShipperPendingRegistration.class)
        )).thenReturn(RedisCompareAndSetResult.NOT_FOUND);

        // Act + Assert
        assertBusinessException(
                ShipperRegistrationErrorCode.OTP_EXPIRED,
                () -> service.claimVerification(
                        EMAIL,
                        SUBMITTED_OTP
                )
        );
    }

    @Test
    void claimVerification_whenCasAlwaysMismatches_throwsAfterRetryLimit() {
        // Arrange
        ShipperPendingRegistration expected =
                activePending();

        when(redisService.get(
                KEY,
                ShipperPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        when(passwordEncoder.matches(
                SUBMITTED_OTP,
                ENCODED_OTP
        )).thenReturn(true);

        when(redisService.compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                any(ShipperPendingRegistration.class)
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
                        any(ShipperPendingRegistration.class)
                );
    }

    // rotateOtp

    @Test
    void rotateOtp_whenResendIsAvailable_rotatesAndReturnsRawOtp() {
        // Arrange
        ShipperPendingRegistration expected =
                resendAvailablePending(1);

        when(redisService.get(
                KEY,
                ShipperPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        when(secureTokenGenerator.generateSixDigitOtp())
                .thenReturn(RAW_OTP);

        when(passwordEncoder.encode(RAW_OTP))
                .thenReturn(NEW_ENCODED_OTP);

        when(redisService.compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                any(ShipperPendingRegistration.class)
        )).thenReturn(RedisCompareAndSetResult.UPDATED);

        // Act
        RegistrationOtpRotationResult result =
                service.rotateOtp(EMAIL);

        // Assert
        ArgumentCaptor<ShipperPendingRegistration> updatedCaptor =
                ArgumentCaptor.forClass(
                        ShipperPendingRegistration.class
                );

        verify(redisService).compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                updatedCaptor.capture()
        );

        ShipperPendingRegistration updated =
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
        ShipperPendingRegistration expected =
                activePending();

        when(redisService.get(
                KEY,
                ShipperPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        // Act + Assert
        assertBusinessException(
                ShipperRegistrationErrorCode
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
        ShipperPendingRegistration expected =
                resendAvailablePending(REGISTER_MAX_RESEND);

        when(redisService.get(
                KEY,
                ShipperPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        // Act + Assert
        assertBusinessException(
                ShipperRegistrationErrorCode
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
        ShipperPendingRegistration expected =
                registrationExpiredPending();

        when(redisService.get(
                KEY,
                ShipperPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        when(redisService.compareAndDelete(KEY, expected))
                .thenReturn(RedisCompareAndDeleteResult.DELETED);

        // Act + Assert
        assertBusinessException(
                ShipperRegistrationErrorCode.SESSION_EXPIRED,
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
        ShipperPendingRegistration expected =
                resendAvailablePending(0);

        when(redisService.get(
                KEY,
                ShipperPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        when(secureTokenGenerator.generateSixDigitOtp())
                .thenReturn(RAW_OTP);

        when(passwordEncoder.encode(RAW_OTP))
                .thenReturn(NEW_ENCODED_OTP);

        when(redisService.compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                any(ShipperPendingRegistration.class)
        )).thenReturn(RedisCompareAndSetResult.NOT_FOUND);

        // Act + Assert
        assertBusinessException(
                ShipperRegistrationErrorCode.OTP_EXPIRED,
                () -> service.rotateOtp(EMAIL)
        );
    }

    @Test
    void rotateOtp_whenCasAlwaysMismatches_throwsAfterRetryLimit() {
        // Arrange
        ShipperPendingRegistration expected =
                resendAvailablePending(0);

        when(redisService.get(
                KEY,
                ShipperPendingRegistration.class
        )).thenReturn(Optional.of(expected));

        when(secureTokenGenerator.generateSixDigitOtp())
                .thenReturn(RAW_OTP);

        when(passwordEncoder.encode(RAW_OTP))
                .thenReturn(NEW_ENCODED_OTP);

        when(redisService.compareAndSetKeepTtl(
                eq(KEY),
                eq(expected),
                any(ShipperPendingRegistration.class)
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
                        any(ShipperPendingRegistration.class)
                );
    }

    // release / consume / remove

    @Test
    void releaseVerification_whenCasUpdates_restoresPendingState() {
        // Arrange
        ShipperPendingRegistration claimed =
                activePending().beginVerification();

        when(redisService.compareAndSetKeepTtl(
                eq(KEY),
                eq(claimed),
                any(ShipperPendingRegistration.class)
        )).thenReturn(RedisCompareAndSetResult.UPDATED);

        // Act
        service.releaseVerification(claimed);

        // Assert
        ArgumentCaptor<ShipperPendingRegistration> restoredCaptor =
                ArgumentCaptor.forClass(
                        ShipperPendingRegistration.class
                );

        verify(redisService).compareAndSetKeepTtl(
                eq(KEY),
                eq(claimed),
                restoredCaptor.capture()
        );

        ShipperPendingRegistration restored =
                restoredCaptor.getValue();

        assertAll(
                () -> assertEquals(
                        ShipperRegistrationVerificationStatus.PENDING,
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
        ShipperPendingRegistration claimed =
                activePending().beginVerification();

        when(redisService.compareAndSetKeepTtl(
                eq(KEY),
                eq(claimed),
                any(ShipperPendingRegistration.class)
        )).thenReturn(RedisCompareAndSetResult.MISMATCH);

        // Act + Assert
        assertDoesNotThrow(
                () -> service.releaseVerification(claimed)
        );
    }

    @Test
    void consume_deletesOnlyClaimedSnapshot() {
        // Arrange
        ShipperPendingRegistration claimed =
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
        ShipperPendingRegistration claimed =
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
        ShipperPendingRegistration created =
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
        ShipperPendingRegistration created =
                activePending();

        when(redisService.compareAndDelete(KEY, created))
                .thenReturn(RedisCompareAndDeleteResult.MISMATCH);

        // Act + Assert
        assertDoesNotThrow(
                () -> service.removeCreated(created)
        );
    }

    // fixtures

    private ShipperRegistrationData registrationData() {
        return new ShipperRegistrationData(
                        PHONE_NUMBER,
                        PASSWORD_HASH
                );
    }

    private ShipperPendingRegistration activePending() {
        return ShipperPendingRegistration.start(
                com.project.delivery.core.constant.AccountType.SHIPPER,
                EMAIL,
                registrationData(),
                ENCODED_OTP,
                Instant.now()
        );
    }

    private ShipperPendingRegistration otpExpiredPending() {
        Instant now = Instant.now();

        ShipperRegistrationVerificationState state =
                new ShipperRegistrationVerificationState(
                        ENCODED_OTP,
                        0,
                        0,
                        now.minusSeconds(1),
                        now.minusSeconds(1),
                        now.plusSeconds(300),
                        ShipperRegistrationVerificationStatus.PENDING
                );

        return pendingWithState(state);
    }

    private ShipperPendingRegistration registrationExpiredPending() {
        Instant now = Instant.now();

        ShipperRegistrationVerificationState state =
                new ShipperRegistrationVerificationState(
                        ENCODED_OTP,
                        0,
                        0,
                        now.minusSeconds(120),
                        now.minusSeconds(120),
                        now.minusSeconds(1),
                        ShipperRegistrationVerificationStatus.PENDING
                );

        return pendingWithState(state);
    }

    private ShipperPendingRegistration maxAttemptPending() {
        Instant now = Instant.now();

        ShipperRegistrationVerificationState state =
                new ShipperRegistrationVerificationState(
                        ENCODED_OTP,
                        REGISTER_MAX_ATTEMPT,
                        0,
                        now.plusSeconds(120),
                        now.minusSeconds(1),
                        now.plusSeconds(300),
                        ShipperRegistrationVerificationStatus.PENDING
                );

        return pendingWithState(state);
    }

    private ShipperPendingRegistration resendAvailablePending(
            int resendCount
    ) {
        Instant now = Instant.now();

        ShipperRegistrationVerificationState state =
                new ShipperRegistrationVerificationState(
                        ENCODED_OTP,
                        0,
                        resendCount,
                        now.plusSeconds(120),
                        now.minusSeconds(1),
                        now.plusSeconds(300),
                        ShipperRegistrationVerificationStatus.PENDING
                );

        return pendingWithState(state);
    }

    private ShipperPendingRegistration pendingWithState(
            ShipperRegistrationVerificationState state
    ) {
        return new ShipperPendingRegistration(
                AccountType.SHIPPER,
                ShipperPendingRegistrationServiceTest.EMAIL,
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




