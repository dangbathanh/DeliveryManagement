package com.project.delivery.shipper.internal.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test cho Redis key factory của Shipper registration.
 *
 * Kiểm tra:
 * - Tạo đúng Redis key từ normalized email.
 * - Từ chối email null, blank hoặc chưa được normalize.
 */

class ShipperRegistrationRedisKeyFactoryTest {

    private static final String NORMALIZED_EMAIL =
            "shipper@example.com";

    @Test
    void pending_whenEmailNormalized_returnsExpectedRedisKey() {
        // Act
        String key = ShipperRegistrationRedisKeyFactory.pending(
                NORMALIZED_EMAIL
        );

        // Assert
        assertEquals(
                "registration:shipper:shipper@example.com",
                key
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
    void pending_whenEmailIsNotNormalized_throwsException(
            String invalidEmail
    ) {
        assertThrows(
                IllegalArgumentException.class,
                () -> ShipperRegistrationRedisKeyFactory.pending(
                        invalidEmail
                )
        );
    }
}



