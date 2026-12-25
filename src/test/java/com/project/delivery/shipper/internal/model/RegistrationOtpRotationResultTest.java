package com.project.delivery.shipper.internal.model;

import com.project.delivery.core.constant.AccountType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test cho kết quả rotate OTP của pending registration.
 *
 * Kiểm tra:
 * - Kết quả hợp lệ chứa updated pending và raw OTP mới.
 * - Pending bắt buộc khác null.
 * - Raw OTP bắt buộc có text.
 */
class RegistrationOtpRotationResultTest {

    private static final String RAW_OTP = "123456";
    private static final Instant NOW =
            Instant.parse("2026-01-01T10:00:00Z");

    @Test
    void constructor_whenInputValid_createsRotationResult() {
        // Arrange
        ShipperPendingRegistration pending =
                pendingRegistration();

        // Act
        RegistrationOtpRotationResult result =
                new RegistrationOtpRotationResult(
                        pending,
                        RAW_OTP
                );

        // Assert
        assertAll(
                () -> assertEquals(
                        pending,
                        result.pending()
                ),
                () -> assertEquals(
                        RAW_OTP,
                        result.rawOtp()
                )
        );
    }

    @Test
    void constructor_whenPendingNull_throwsException() {
        assertThrows(
                NullPointerException.class,
                () -> new RegistrationOtpRotationResult(
                        null,
                        RAW_OTP
                )
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t"})
    void constructor_whenRawOtpHasNoText_throwsException(
            String invalidRawOtp
    ) {
        assertThrows(
                IllegalArgumentException.class,
                () -> new RegistrationOtpRotationResult(
                        pendingRegistration(),
                        invalidRawOtp
                )
        );
    }

    private ShipperPendingRegistration pendingRegistration() {
        return ShipperPendingRegistration.start(
                AccountType.SHIPPER,
                "shipper@example.com",
                new ShipperRegistrationData(
                        "0912345678",
                        "encoded-password"
                ),
                "encoded-otp",
                NOW
        );
    }
}

