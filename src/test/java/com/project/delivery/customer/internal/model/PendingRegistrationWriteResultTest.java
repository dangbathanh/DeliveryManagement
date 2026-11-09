package com.project.delivery.customer.internal.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test cho kết quả tạo hoặc cập nhật pending registration.
 *
 * Kiểm tra:
 * - Factory created trả pending, created=true và raw OTP.
 * - Factory updated trả pending, created=false và không có raw OTP.
 * - Các tổ hợp created/rawOtp không hợp lệ bị từ chối.
 */
class PendingRegistrationWriteResultTest {

    private static final String RAW_OTP = "123456";
    private static final Instant NOW =
            Instant.parse("2026-01-01T10:00:00Z");

    @Test
    void created_whenInputValid_returnsCreatedResultWithRawOtp() {
        // Arrange
        CustomerPendingRegistration pending =
                pendingRegistration();

        // Act
        PendingRegistrationWriteResult result =
                PendingRegistrationWriteResult.created(
                        pending,
                        RAW_OTP
                );

        // Assert
        assertAll(
                () -> assertEquals(
                        pending,
                        result.pending()
                ),
                () -> assertTrue(result.created()),
                () -> assertEquals(
                        RAW_OTP,
                        result.rawOtp()
                )
        );
    }

    @Test
    void updated_whenPendingValid_returnsUpdatedResultWithoutRawOtp() {
        // Arrange
        CustomerPendingRegistration pending =
                pendingRegistration();

        // Act
        PendingRegistrationWriteResult result =
                PendingRegistrationWriteResult.updated(
                        pending
                );

        // Assert
        assertAll(
                () -> assertEquals(
                        pending,
                        result.pending()
                ),
                () -> assertFalse(result.created()),
                () -> assertNull(result.rawOtp())
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t"})
    void created_whenRawOtpHasNoText_throwsException(
            String invalidRawOtp
    ) {
        CustomerPendingRegistration pending =
                pendingRegistration();

        assertThrows(
                IllegalArgumentException.class,
                () -> PendingRegistrationWriteResult.created(
                        pending,
                        invalidRawOtp
                )
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "123456"})
    void constructor_whenUpdatedResultContainsRawOtp_throwsException(
            String unexpectedRawOtp
    ) {
        CustomerPendingRegistration pending =
                pendingRegistration();

        assertThrows(
                IllegalArgumentException.class,
                () -> new PendingRegistrationWriteResult(
                        pending,
                        false,
                        unexpectedRawOtp
                )
        );
    }

    @Test
    void created_whenPendingNull_throwsException() {
        assertThrows(
                NullPointerException.class,
                () -> PendingRegistrationWriteResult.created(
                        null,
                        RAW_OTP
                )
        );
    }

    @Test
    void updated_whenPendingNull_throwsException() {
        assertThrows(
                NullPointerException.class,
                () -> PendingRegistrationWriteResult.updated(
                        null
                )
        );
    }

    private CustomerPendingRegistration pendingRegistration() {
        return CustomerPendingRegistration.start(
                "customer@example.com",
                new CustomerRegistrationData(
                        "0912345678",
                        "customer-name",
                        "encoded-password"
                ),
                "encoded-otp",
                NOW
        );
    }
}