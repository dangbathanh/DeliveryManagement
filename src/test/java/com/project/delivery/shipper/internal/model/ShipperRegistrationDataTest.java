package com.project.delivery.shipper.internal.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class ShipperRegistrationDataTest {
    private static final String PHONE_NUMBER = "0912345678";

    @Test
    void constructor_whenInputValid_createsRegistrationData() {
        ShipperRegistrationData data = new ShipperRegistrationData(
                PHONE_NUMBER
        );
        assertAll(
                () -> assertEquals(PHONE_NUMBER, data.phoneNumber())
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t"})
    void constructor_whenPhoneNumberHasNoText_throwsException(String value) {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ShipperRegistrationData(value)
        );
    }
}
