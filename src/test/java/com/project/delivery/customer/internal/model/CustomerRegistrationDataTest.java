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
 * - Phone number và username không được null,
 *   rỗng hoặc chỉ chứa khoảng trắng.
 */

class CustomerRegistrationDataTest {

    private static final String PHONE_NUMBER = "0912345678";
    private static final String USERNAME = "customer-name";

    @Test
    void constructor_whenInputValid_createsRegistrationData() {
        // Act
        CustomerRegistrationData data =
                new CustomerRegistrationData(
                        PHONE_NUMBER,
                        USERNAME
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
                        USERNAME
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
                        invalidUsername
                )
        );
    }
}
