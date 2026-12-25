package com.project.delivery.shipper.internal.mapper;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.shipper.internal.model.ShipperPendingRegistration;
import com.project.delivery.shipper.internal.model.ShipperRegistrationData;
import com.project.delivery.shipper.internal.model.ShipperRegistrationVerificationState;
import com.project.delivery.shipper.internal.model.ShipperRegistrationVerificationStatus;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipperRegistrationOtpMapperTest {

    private final ShipperRegistrationOtpMapper mapper =
            new ShipperRegistrationOtpMapper() {
            };

    @Test
    void toResponse_whenDeadlinesAreInFuture_mapsEmailAndRemainingSeconds() {
        // Arrange
        Instant baseTime = Instant.now();

        Instant otpExpiredAt = baseTime.plusSeconds(120);
        Instant resendAvailableAt = baseTime.plusSeconds(60);
        Instant registrationExpiredAt = baseTime.plusSeconds(600);

        ShipperPendingRegistration pending = createPending(
                otpExpiredAt,
                resendAvailableAt,
                registrationExpiredAt
        );

        Instant beforeMapping = Instant.now();

        // Act
        var response = mapper.toResponse(pending);

        Instant afterMapping = Instant.now();

        // Assert
        assertAll(
                () -> assertEquals(
                        "shipper@example.com",
                        response.email()
                ),
                () -> assertRemainingSecondsBetween(
                        response.otpExpiresInSeconds(),
                        beforeMapping,
                        afterMapping,
                        otpExpiredAt
                ),
                () -> assertRemainingSecondsBetween(
                        response.resendAvailableInSeconds(),
                        beforeMapping,
                        afterMapping,
                        resendAvailableAt
                ),
                () -> assertRemainingSecondsBetween(
                        response.registrationSessionExpiresInSeconds(),
                        beforeMapping,
                        afterMapping,
                        registrationExpiredAt
                )
        );
    }

    @Test
    void toResponse_whenDeadlinesAreInPast_returnsZeroSeconds() {
        // Arrange
        Instant past = Instant.now().minusSeconds(10);

        ShipperPendingRegistration pending = createPending(
                past,
                past,
                past
        );

        // Act
        var response = mapper.toResponse(pending);

        // Assert
        assertAll(
                () -> assertEquals(0, response.otpExpiresInSeconds()),
                () -> assertEquals(0, response.resendAvailableInSeconds()),
                () -> assertEquals(
                        0,
                        response.registrationSessionExpiresInSeconds()
                )
        );
    }

    private ShipperPendingRegistration createPending(
            Instant otpExpiredAt,
            Instant resendAvailableAt,
            Instant registrationExpiredAt
    ) {
        ShipperRegistrationData registrationData =
                new ShipperRegistrationData(
                        "0901234567",
                        "encoded-password"
                );

        ShipperRegistrationVerificationState verificationState =
                new ShipperRegistrationVerificationState(
                        "encoded-otp",
                        0,
                        0,
                        otpExpiredAt,
                        resendAvailableAt,
                        registrationExpiredAt,
                        ShipperRegistrationVerificationStatus.PENDING
                );

        return new ShipperPendingRegistration(
                AccountType.SHIPPER,
                "shipper@example.com",
                registrationData,
                verificationState
        );
    }

    private void assertRemainingSecondsBetween(
            Integer actualSeconds,
            Instant beforeMapping,
            Instant afterMapping,
            Instant target
    ) {
        int minimumExpected = Math.max(
                0,
                Math.toIntExact(
                        Duration.between(afterMapping, target).toSeconds()
                )
        );

        int maximumExpected = Math.max(
                0,
                Math.toIntExact(
                        Duration.between(beforeMapping, target).toSeconds()
                )
        );

        assertTrue(
                actualSeconds >= minimumExpected
                        && actualSeconds <= maximumExpected,
                () -> "Expected seconds between "
                        + minimumExpected
                        + " and "
                        + maximumExpected
                        + ", but was "
                        + actualSeconds
        );
    }
}



