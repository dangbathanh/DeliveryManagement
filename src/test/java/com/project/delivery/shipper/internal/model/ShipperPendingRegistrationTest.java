package com.project.delivery.shipper.internal.model;

import com.project.delivery.core.constant.AccountType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test cho pending registration của Shipper.
 *
 * Kiểm tra:
 * - Account type, normalized email và các thành phần bắt buộc.
 * - Khởi tạo pending registration.
 * - Cập nhật registration data khi trạng thái còn PENDING.
 * - Delegate các transition OTP xuống verification state.
 */

class ShipperPendingRegistrationTest {

    private static final String NORMALIZED_EMAIL =
            "shipper@example.com";
    private static final String OTP_HASH = "encoded-otp";
    private static final Instant NOW =
            Instant.parse("2026-01-01T10:00:00Z");

    private static final ShipperRegistrationData REGISTRATION_DATA =
            new ShipperRegistrationData(
                        "0912345678",
                        "encoded-password"
                );

    @Test
    void constructor_whenInputValid_createsPendingRegistration() {
        // Arrange
        ShipperRegistrationVerificationState verificationState =
                pendingVerificationState();

        // Act
        ShipperPendingRegistration pending =
                new ShipperPendingRegistration(
                        AccountType.SHIPPER,
                        NORMALIZED_EMAIL,
                        REGISTRATION_DATA,
                        verificationState
                );

        // Assert
        assertAll(
                () -> assertEquals(
                        AccountType.SHIPPER,
                        pending.accountType()
                ),
                () -> assertEquals(
                        NORMALIZED_EMAIL,
                        pending.normalizedEmail()
                ),
                () -> assertEquals(
                        REGISTRATION_DATA,
                        pending.registrationData()
                ),
                () -> assertEquals(
                        verificationState,
                        pending.verificationState()
                )
        );
    }

    @ParameterizedTest
    @EnumSource(
            value = AccountType.class,
            names = {"CUSTOMER", "ADMIN"}
    )
    void constructor_whenAccountTypeIsNotShipper_throwsException(
            AccountType invalidAccountType
    ) {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ShipperPendingRegistration(
                        invalidAccountType,
                        NORMALIZED_EMAIL,
                        REGISTRATION_DATA,
                        pendingVerificationState()
                )
        );
    }

    @Test
    void constructor_whenAccountTypeNull_throwsException() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ShipperPendingRegistration(
                        null,
                        NORMALIZED_EMAIL,
                        REGISTRATION_DATA,
                        pendingVerificationState()
                )
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ",
            "   ",
            "Shipper@Example.com",
            " shipper@example.com ",
            "shipper@example.com "
    })
    void constructor_whenEmailIsNotNormalized_throwsException(
            String invalidEmail
    ) {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ShipperPendingRegistration(
                        AccountType.SHIPPER,
                        invalidEmail,
                        REGISTRATION_DATA,
                        pendingVerificationState()
                )
        );
    }

    @Test
    void constructor_whenRegistrationDataNull_throwsException() {
        assertThrows(
                NullPointerException.class,
                () -> new ShipperPendingRegistration(
                        AccountType.SHIPPER,
                        NORMALIZED_EMAIL,
                        null,
                        pendingVerificationState()
                )
        );
    }

    @Test
    void constructor_whenVerificationStateNull_throwsException() {
        assertThrows(
                NullPointerException.class,
                () -> new ShipperPendingRegistration(
                        AccountType.SHIPPER,
                        NORMALIZED_EMAIL,
                        REGISTRATION_DATA,
                        null
                )
        );
    }

    @Test
    void start_whenInputValid_createsShipperPendingState() {
        // Act
        ShipperPendingRegistration pending =
                ShipperPendingRegistration.start(
                        AccountType.SHIPPER,
                        NORMALIZED_EMAIL,
                        REGISTRATION_DATA,
                        OTP_HASH,
                        NOW
                );

        // Assert
        assertAll(
                () -> assertEquals(
                        AccountType.SHIPPER,
                        pending.accountType()
                ),
                () -> assertEquals(
                        NORMALIZED_EMAIL,
                        pending.normalizedEmail()
                ),
                () -> assertEquals(
                        REGISTRATION_DATA,
                        pending.registrationData()
                ),
                () -> assertEquals(
                        OTP_HASH,
                        pending.verificationState().otpHash()
                ),
                () -> assertEquals(
                        ShipperRegistrationVerificationStatus.PENDING,
                        pending.verificationState().status()
                )
        );
    }

    @Test
    void updateRegistrationData_whenPending_replacesOnlyRegistrationData() {
        // Arrange
        ShipperPendingRegistration original =
                pendingRegistration();

        ShipperRegistrationData latestData =
                new ShipperRegistrationData(
                        "0987654321",
                        "new-encoded-password"
                );

        // Act
        ShipperPendingRegistration updated =
                original.updateRegistrationData(latestData);

        // Assert
        assertAll(
                () -> assertEquals(
                        latestData,
                        updated.registrationData()
                ),
                () -> assertEquals(
                        original.accountType(),
                        updated.accountType()
                ),
                () -> assertEquals(
                        original.normalizedEmail(),
                        updated.normalizedEmail()
                ),
                () -> assertEquals(
                        original.verificationState(),
                        updated.verificationState()
                )
        );
    }

    @Test
    void updateRegistrationData_whenVerifying_throwsException() {
        // Arrange
        ShipperPendingRegistration verifying =
                pendingRegistration().beginVerification();

        ShipperRegistrationData latestData =
                new ShipperRegistrationData(
                        "0987654321",
                        "new-encoded-password"
                );

        // Act + Assert
        assertThrows(
                IllegalStateException.class,
                () -> verifying.updateRegistrationData(latestData)
        );
    }

    @Test
    void withWrongAttempt_whenPending_delegatesToVerificationState() {
        // Arrange
        ShipperPendingRegistration original =
                pendingRegistration();

        // Act
        ShipperPendingRegistration updated =
                original.withWrongAttempt();

        // Assert
        assertAll(
                () -> assertEquals(
                        original.verificationState().attemptCount() + 1,
                        updated.verificationState().attemptCount()
                ),
                () -> assertEquals(
                        original.registrationData(),
                        updated.registrationData()
                ),
                () -> assertEquals(
                        original.normalizedEmail(),
                        updated.normalizedEmail()
                ),
                () -> assertEquals(
                        ShipperRegistrationVerificationStatus.PENDING,
                        updated.verificationState().status()
                )
        );
    }

    @Test
    void withNewOtp_whenPending_delegatesToVerificationState() {
        // Arrange
        ShipperPendingRegistration original =
                pendingRegistration();

        String newOtpHash = "new-encoded-otp";
        Instant resendTime = NOW.plusSeconds(30);

        // Act
        ShipperPendingRegistration updated =
                original.withNewOtp(
                        newOtpHash,
                        resendTime
                );

        // Assert
        assertAll(
                () -> assertEquals(
                        newOtpHash,
                        updated.verificationState().otpHash()
                ),
                () -> assertEquals(
                        original.verificationState().resendCount() + 1,
                        updated.verificationState().resendCount()
                ),
                () -> assertEquals(
                        original.verificationState().registrationExpiredAt(),
                        updated.verificationState().registrationExpiredAt()
                ),
                () -> assertEquals(
                        original.registrationData(),
                        updated.registrationData()
                )
        );
    }

    @Test
    void beginVerification_whenPending_delegatesToVerificationState() {
        // Arrange
        ShipperPendingRegistration original =
                pendingRegistration();

        // Act
        ShipperPendingRegistration updated =
                original.beginVerification();

        // Assert
        assertAll(
                () -> assertEquals(
                        ShipperRegistrationVerificationStatus.VERIFYING,
                        updated.verificationState().status()
                ),
                () -> assertEquals(
                        original.accountType(),
                        updated.accountType()
                ),
                () -> assertEquals(
                        original.normalizedEmail(),
                        updated.normalizedEmail()
                ),
                () -> assertEquals(
                        original.registrationData(),
                        updated.registrationData()
                )
        );
    }

    @Test
    void releaseVerificationClaim_whenVerifying_delegatesToVerificationState() {
        // Arrange
        ShipperPendingRegistration verifying =
                pendingRegistration().beginVerification();

        // Act
        ShipperPendingRegistration released =
                verifying.releaseVerificationClaim();

        // Assert
        assertAll(
                () -> assertEquals(
                        ShipperRegistrationVerificationStatus.PENDING,
                        released.verificationState().status()
                ),
                () -> assertEquals(
                        verifying.accountType(),
                        released.accountType()
                ),
                () -> assertEquals(
                        verifying.normalizedEmail(),
                        released.normalizedEmail()
                ),
                () -> assertEquals(
                        verifying.registrationData(),
                        released.registrationData()
                )
        );
    }

    private ShipperPendingRegistration pendingRegistration() {
        return ShipperPendingRegistration.start(
                AccountType.SHIPPER,
                NORMALIZED_EMAIL,
                REGISTRATION_DATA,
                OTP_HASH,
                NOW
        );
    }

    private ShipperRegistrationVerificationState pendingVerificationState() {
        return ShipperRegistrationVerificationState.start(
                OTP_HASH,
                NOW
        );
    }
}



