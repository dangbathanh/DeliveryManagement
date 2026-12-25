package com.project.delivery.customer.internal.mapper;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.customer.internal.model.CustomerPendingRegistration;
import com.project.delivery.customer.internal.model.CustomerRegistrationData;
import com.project.delivery.customer.internal.model.CustomerRegistrationVerificationState;
import com.project.delivery.customer.internal.model.CustomerRegistrationVerificationStatus;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomerRegistrationOtpMapperTest {

    private final CustomerRegistrationOtpMapper mapper =
            new CustomerRegistrationOtpMapper() {
            };

    @Test
    void toResponse_whenDeadlinesAreInFuture_mapsEmailAndRemainingSeconds() {
        // Arrange
        Instant baseTime = Instant.now();

        Instant otpExpiredAt = baseTime.plusSeconds(120);
        Instant resendAvailableAt = baseTime.plusSeconds(60);
        Instant registrationExpiredAt = baseTime.plusSeconds(600);

        CustomerPendingRegistration pending = createPending(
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
                        "customer@example.com",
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

        CustomerPendingRegistration pending = createPending(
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

    private CustomerPendingRegistration createPending(
            Instant otpExpiredAt,
            Instant resendAvailableAt,
            Instant registrationExpiredAt
    ) {
        CustomerRegistrationData registrationData =
                new CustomerRegistrationData(
                        "0901234567",
                        "customer-name",
                        "encoded-password"
                );

        CustomerRegistrationVerificationState verificationState =
                new CustomerRegistrationVerificationState(
                        "encoded-otp",
                        0,
                        0,
                        otpExpiredAt,
                        resendAvailableAt,
                        registrationExpiredAt,
                        CustomerRegistrationVerificationStatus.PENDING
                );

        return new CustomerPendingRegistration(
                AccountType.CUSTOMER,
                "customer@example.com",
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