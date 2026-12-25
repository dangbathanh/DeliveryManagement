package com.project.delivery.customer.internal.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test cho dữ liệu đăng ký Customer.
 *
 * Kiểm tra:
 * - Tạo registration data với input hợp lệ.
 * - Phone number, username và password hash không được null,
 *   rỗng hoặc chỉ chứa khoảng trắng.
 */

class CustomerRegistrationDataTest {

    private static final String PHONE_NUMBER = "0912345678";
    private static final String USERNAME = "customer-name";
    private static final String PASSWORD_HASH = "encoded-password";

    @Test
    void constructor_whenInputValid_createsRegistrationData() {
        // Act
        CustomerRegistrationData data =
                new CustomerRegistrationData(
                        PHONE_NUMBER,
                        USERNAME,
                        PASSWORD_HASH
                );

        // Assert
        assertAll(
                () -> assertEquals(
                        PHONE_NUMBER,
                        data.phoneNumber()
                ),
                () -> assertEquals(
                        USERNAME,
                        data.username()
                ),
                () -> assertEquals(
                        PASSWORD_HASH,
                        data.passwordHash()
                )
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t"})
    void constructor_whenPhoneNumberHasNoText_throwsException(
            String invalidPhoneNumber
    ) {
        assertThrows(
                IllegalArgumentException.class,
                () -> new CustomerRegistrationData(
                        invalidPhoneNumber,
                        USERNAME,
                        PASSWORD_HASH
                )
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t"})
    void constructor_whenUsernameHasNoText_throwsException(
            String invalidUsername
    ) {
        assertThrows(
                IllegalArgumentException.class,
                () -> new CustomerRegistrationData(
                        PHONE_NUMBER,
                        invalidUsername,
                        PASSWORD_HASH
                )
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t"})
    void constructor_whenPasswordHashHasNoText_throwsException(
            String invalidPasswordHash
    ) {
        assertThrows(
                IllegalArgumentException.class,
                () -> new CustomerRegistrationData(
                        PHONE_NUMBER,
                        USERNAME,
                        invalidPasswordHash
                )
        );
    }
}