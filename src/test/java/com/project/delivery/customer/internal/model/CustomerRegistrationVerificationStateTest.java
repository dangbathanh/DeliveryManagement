package com.project.delivery.customer.internal.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static com.project.delivery.core.constant.BaseConstant.REGISTER_OTP_TTL;
import static com.project.delivery.core.constant.BaseConstant.REGISTER_RESEND_COOLDOWN;
import static com.project.delivery.core.constant.BaseConstant.REGISTER_SESSION_TTL;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test cho state machine xác thực OTP đăng ký Customer.
 *
 * Kiểm tra:
 * - Trạng thái và các mốc thời gian khi khởi tạo.
 * - Các transition PENDING → VERIFYING → PENDING.
 * - Việc tăng attempt/resend và thay OTP.
 * - Các điều kiện luôn đúng và transition không hợp lệ.
 */

class CustomerRegistrationVerificationStateTest {

    private static final String OTP_HASH = "encoded-otp";
    private static final Instant NOW =
            Instant.parse("2026-01-01T10:00:00Z");

    @Test
    void start_whenInputValid_createsInitialPendingState() {
        // Arrange: dữ liệu đầu vào nằm ở OTP_HASH và NOW.

        // Act
        CustomerRegistrationVerificationState state =
                CustomerRegistrationVerificationState.start(
                        OTP_HASH,
                        NOW
                );

        // Assert
        assertAll(
                () -> assertEquals(OTP_HASH, state.otpHash()),
                () -> assertEquals(0, state.attemptCount()),
                () -> assertEquals(0, state.resendCount()),
                () -> assertEquals(
                        NOW.plus(REGISTER_OTP_TTL),
                        state.otpExpiredAt()
                ),
                () -> assertEquals(
                        NOW.plus(REGISTER_RESEND_COOLDOWN),
                        state.resendAvailableAt()
                ),
                () -> assertEquals(
                        NOW.plus(REGISTER_SESSION_TTL),
                        state.registrationExpiredAt()
                ),
                () -> assertEquals(
                        CustomerRegistrationVerificationStatus.PENDING,
                        state.status()
                )
        );
    }

    @Test
    void withWrongAttempt_whenPending_incrementsOnlyAttemptCount() {
        // Arrange
        CustomerRegistrationVerificationState original =
                pendingState();

        // Act
        CustomerRegistrationVerificationState updated =
                original.withWrongAttempt();

        // Assert
        assertAll(
                () -> assertEquals(
                        original.attemptCount() + 1,
                        updated.attemptCount()
                ),
                () -> assertEquals(
                        original.otpHash(),
                        updated.otpHash()
                ),
                () -> assertEquals(
                        original.resendCount(),
                        updated.resendCount()
                ),
                () -> assertEquals(
                        original.otpExpiredAt(),
                        updated.otpExpiredAt()
                ),
                () -> assertEquals(
                        original.resendAvailableAt(),
                        updated.resendAvailableAt()
                ),
                () -> assertEquals(
                        original.registrationExpiredAt(),
                        updated.registrationExpiredAt()
                ),
                () -> assertEquals(
                        CustomerRegistrationVerificationStatus.PENDING,
                        updated.status()
                )
        );
    }

    @Test
    void withNewOtp_whenPending_replacesOtpAndPreservesSessionExpiration() {
        // Arrange
        CustomerRegistrationVerificationState original =
                pendingState();

        String newOtpHash = "new-encoded-otp";
        Instant resendTime = NOW.plusSeconds(30);

        // Act
        CustomerRegistrationVerificationState updated =
                original.withNewOtp(
                        newOtpHash,
                        resendTime
                );

        // Assert
        assertAll(
                () -> assertEquals(
                        newOtpHash,
                        updated.otpHash()
                ),
                () -> assertEquals(
                        original.attemptCount(),
                        updated.attemptCount()
                ),
                () -> assertEquals(
                        original.resendCount() + 1,
                        updated.resendCount()
                ),
                () -> assertEquals(
                        resendTime.plus(REGISTER_OTP_TTL),
                        updated.otpExpiredAt()
                ),
                () -> assertEquals(
                        resendTime.plus(REGISTER_RESEND_COOLDOWN),
                        updated.resendAvailableAt()
                ),
                () -> assertEquals(
                        original.registrationExpiredAt(),
                        updated.registrationExpiredAt()
                ),
                () -> assertEquals(
                        CustomerRegistrationVerificationStatus.PENDING,
                        updated.status()
                )
        );
    }

    @Test
    void beginVerification_whenPending_changesStatusToVerifying() {
        // Arrange
        CustomerRegistrationVerificationState original =
                pendingState();

        // Act
        CustomerRegistrationVerificationState updated =
                original.beginVerification();

        // Assert
        assertAll(
                () -> assertEquals(
                        CustomerRegistrationVerificationStatus.VERIFYING,
                        updated.status()
                ),
                () -> assertEquals(
                        original.otpHash(),
                        updated.otpHash()
                ),
                () -> assertEquals(
                        original.attemptCount(),
                        updated.attemptCount()
                ),
                () -> assertEquals(
                        original.resendCount(),
                        updated.resendCount()
                ),
                () -> assertEquals(
                        original.otpExpiredAt(),
                        updated.otpExpiredAt()
                ),
                () -> assertEquals(
                        original.registrationExpiredAt(),
                        updated.registrationExpiredAt()
                )
        );
    }

    @Test
    void releaseVerificationClaim_whenVerifying_changesStatusToPending() {
        // Arrange
        CustomerRegistrationVerificationState verifying =
                pendingState().beginVerification();

        // Act
        CustomerRegistrationVerificationState released =
                verifying.releaseVerificationClaim();

        // Assert
        assertAll(
                () -> assertEquals(
                        CustomerRegistrationVerificationStatus.PENDING,
                        released.status()
                ),
                () -> assertEquals(
                        verifying.otpHash(),
                        released.otpHash()
                ),
                () -> assertEquals(
                        verifying.attemptCount(),
                        released.attemptCount()
                ),
                () -> assertEquals(
                        verifying.resendCount(),
                        released.resendCount()
                ),
                () -> assertEquals(
                        verifying.registrationExpiredAt(),
                        released.registrationExpiredAt()
                )
        );
    }

    @Test
    void withWrongAttempt_whenVerifying_throwsException() {
        // Arrange
        CustomerRegistrationVerificationState verifying =
                pendingState().beginVerification();

        // Act + Assert
        assertThrows(
                IllegalStateException.class,
                verifying::withWrongAttempt
        );
    }

    @Test
    void withNewOtp_whenVerifying_throwsException() {
        // Arrange
        CustomerRegistrationVerificationState verifying =
                pendingState().beginVerification();

        // Act + Assert
        assertThrows(
                IllegalStateException.class,
                () -> verifying.withNewOtp(
                        "new-encoded-otp",
                        NOW.plusSeconds(30)
                )
        );
    }

    @Test
    void beginVerification_whenAlreadyVerifying_throwsException() {
        // Arrange
        CustomerRegistrationVerificationState verifying =
                pendingState().beginVerification();

        // Act + Assert
        assertThrows(
                IllegalStateException.class,
                verifying::beginVerification
        );
    }

    @Test
    void releaseVerificationClaim_whenPending_throwsException() {
        // Arrange
        CustomerRegistrationVerificationState pending =
                pendingState();

        // Act + Assert
        assertThrows(
                IllegalStateException.class,
                pending::releaseVerificationClaim
        );
    }

    @Test
    void constructor_whenOtpHashBlank_throwsException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new CustomerRegistrationVerificationState(
                        " ",
                        0,
                        0,
                        NOW.plus(REGISTER_OTP_TTL),
                        NOW.plus(REGISTER_RESEND_COOLDOWN),
                        NOW.plus(REGISTER_SESSION_TTL),
                        CustomerRegistrationVerificationStatus.PENDING
                )
        );
    }

    @Test
    void constructor_whenAttemptCountNegative_throwsException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new CustomerRegistrationVerificationState(
                        OTP_HASH,
                        -1,
                        0,
                        NOW.plus(REGISTER_OTP_TTL),
                        NOW.plus(REGISTER_RESEND_COOLDOWN),
                        NOW.plus(REGISTER_SESSION_TTL),
                        CustomerRegistrationVerificationStatus.PENDING
                )
        );
    }

    @Test
    void constructor_whenResendCountNegative_throwsException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new CustomerRegistrationVerificationState(
                        OTP_HASH,
                        0,
                        -1,
                        NOW.plus(REGISTER_OTP_TTL),
                        NOW.plus(REGISTER_RESEND_COOLDOWN),
                        NOW.plus(REGISTER_SESSION_TTL),
                        CustomerRegistrationVerificationStatus.PENDING
                )
        );
    }

    @Test
    void start_whenNowNull_throwsException() {
        assertThrows(
                NullPointerException.class,
                () -> CustomerRegistrationVerificationState.start(
                        OTP_HASH,
                        null
                )
        );
    }

    private CustomerRegistrationVerificationState pendingState() {
        return CustomerRegistrationVerificationState.start(
                OTP_HASH,
                NOW
        );
    }
}