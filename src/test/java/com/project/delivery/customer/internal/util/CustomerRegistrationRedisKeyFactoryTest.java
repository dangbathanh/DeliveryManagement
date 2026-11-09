package com.project.delivery.customer.internal.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test cho Redis key factory của Customer registration.
 *
 * Kiểm tra:
 * - Tạo đúng Redis key từ normalized email.
 * - Từ chối email null, blank hoặc chưa được normalize.
 */

class CustomerRegistrationRedisKeyFactoryTest {

    private static final String NORMALIZED_EMAIL =
            "customer@example.com";

    @Test
    void pending_whenEmailNormalized_returnsExpectedRedisKey() {
        // Act
        String key = CustomerRegistrationRedisKeyFactory.pending(
                NORMALIZED_EMAIL
        );

        // Assert
        assertEquals(
                "registration:customer:customer@example.com",
                key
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
    void pending_whenEmailIsNotNormalized_throwsException(
            String invalidEmail
    ) {
        assertThrows(
                IllegalArgumentException.class,
                () -> CustomerRegistrationRedisKeyFactory.pending(
                        invalidEmail
                )
        );
    }
}