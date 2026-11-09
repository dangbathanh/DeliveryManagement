package com.project.delivery.customer.internal.model;

import com.project.delivery.core.constant.AccountType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test cho pending registration của Customer.
 *
 * Kiểm tra:
 * - Account type, normalized email và các thành phần bắt buộc.
 * - Khởi tạo pending registration.
 * - Cập nhật registration data khi trạng thái còn PENDING.
 * - Delegate các transition OTP xuống verification state.
 */

class CustomerPendingRegistrationTest {

    private static final String NORMALIZED_EMAIL =
            "customer@example.com";
    private static final String OTP_HASH = "encoded-otp";
    private static final Instant NOW =
            Instant.parse("2026-01-01T10:00:00Z");

    private static final CustomerRegistrationData REGISTRATION_DATA =
            new CustomerRegistrationData(
                    "0912345678",
                    "customer-name",
                    "encoded-password"
            );

    @Test
    void constructor_whenInputValid_createsPendingRegistration() {
        // Arrange
        CustomerRegistrationVerificationState verificationState =
                pendingVerificationState();

        // Act
        CustomerPendingRegistration pending =
                new CustomerPendingRegistration(
                        AccountType.CUSTOMER,
                        NORMALIZED_EMAIL,
                        REGISTRATION_DATA,
                        verificationState
                );

        // Assert
        assertAll(
                () -> assertEquals(
                        AccountType.CUSTOMER,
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
            names = {"SHIPPER", "ADMIN"}
    )
    void constructor_whenAccountTypeIsNotCustomer_throwsException(
            AccountType invalidAccountType
    ) {
        assertThrows(
                IllegalArgumentException.class,
                () -> new CustomerPendingRegistration(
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
                () -> new CustomerPendingRegistration(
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
            "Customer@Example.com",
            " customer@example.com ",
            "customer@example.com "
    })
    void constructor_whenEmailIsNotNormalized_throwsException(
            String invalidEmail
    ) {
        assertThrows(
                IllegalArgumentException.class,
                () -> new CustomerPendingRegistration(
                        AccountType.CUSTOMER,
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
                () -> new CustomerPendingRegistration(
                        AccountType.CUSTOMER,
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
                () -> new CustomerPendingRegistration(
                        AccountType.CUSTOMER,
                        NORMALIZED_EMAIL,
                        REGISTRATION_DATA,
                        null
                )
        );
    }

    @Test
    void start_whenInputValid_createsCustomerPendingState() {
        // Act
        CustomerPendingRegistration pending =
                CustomerPendingRegistration.start(
                        NORMALIZED_EMAIL,
                        REGISTRATION_DATA,
                        OTP_HASH,
                        NOW
                );

        // Assert
        assertAll(
                () -> assertEquals(
                        AccountType.CUSTOMER,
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
                        CustomerRegistrationVerificationStatus.PENDING,
                        pending.verificationState().status()
                )
        );
    }

    @Test
    void updateRegistrationData_whenPending_replacesOnlyRegistrationData() {
        // Arrange
        CustomerPendingRegistration original =
                pendingRegistration();

        CustomerRegistrationData latestData =
                new CustomerRegistrationData(
                        "0987654321",
                        "new-customer-name",
                        "new-encoded-password"
                );

        // Act
        CustomerPendingRegistration updated =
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
        CustomerPendingRegistration verifying =
                pendingRegistration().beginVerification();

        CustomerRegistrationData latestData =
                new CustomerRegistrationData(
                        "0987654321",
                        "new-customer-name",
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
        CustomerPendingRegistration original =
                pendingRegistration();

        // Act
        CustomerPendingRegistration updated =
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
                        CustomerRegistrationVerificationStatus.PENDING,
                        updated.verificationState().status()
                )
        );
    }

    @Test
    void withNewOtp_whenPending_delegatesToVerificationState() {
        // Arrange
        CustomerPendingRegistration original =
                pendingRegistration();

        String newOtpHash = "new-encoded-otp";
        Instant resendTime = NOW.plusSeconds(30);

        // Act
        CustomerPendingRegistration updated =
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
        CustomerPendingRegistration original =
                pendingRegistration();

        // Act
        CustomerPendingRegistration updated =
                original.beginVerification();

        // Assert
        assertAll(
                () -> assertEquals(
                        CustomerRegistrationVerificationStatus.VERIFYING,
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
        CustomerPendingRegistration verifying =
                pendingRegistration().beginVerification();

        // Act
        CustomerPendingRegistration released =
                verifying.releaseVerificationClaim();

        // Assert
        assertAll(
                () -> assertEquals(
                        CustomerRegistrationVerificationStatus.PENDING,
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

    private CustomerPendingRegistration pendingRegistration() {
        return CustomerPendingRegistration.start(
                NORMALIZED_EMAIL,
                REGISTRATION_DATA,
                OTP_HASH,
                NOW
        );
    }

    private CustomerRegistrationVerificationState pendingVerificationState() {
        return CustomerRegistrationVerificationState.start(
                OTP_HASH,
                NOW
        );
    }
}