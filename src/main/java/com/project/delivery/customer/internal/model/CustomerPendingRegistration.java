package com.project.delivery.customer.internal.model;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.util.AccountInputNormalizer;

import java.time.Instant;
import java.util.Objects;

public record CustomerPendingRegistration(
        AccountType accountType,
        String normalizedEmail,
        CustomerRegistrationData registrationData,
        CustomerRegistrationVerificationState verificationState
) {

    public CustomerPendingRegistration {
        if (accountType != AccountType.CUSTOMER) {
            throw new IllegalArgumentException(
                    "Customer registration account type is required"
            );
        }

        requireNormalizedEmail(normalizedEmail);
        Objects.requireNonNull(
                registrationData,
                "Customer registration data must not be null"
        );
        Objects.requireNonNull(
                verificationState,
                "Customer registration verification state must not be null"
        );
    }

    public static CustomerPendingRegistration start(
            String normalizedEmail,
            CustomerRegistrationData registrationData,
            String otpHash,
            Instant now
    ) {
        return new CustomerPendingRegistration(
                AccountType.CUSTOMER,
                normalizedEmail,
                registrationData,
                CustomerRegistrationVerificationState.start(otpHash, now)
        );
    }

    public CustomerPendingRegistration updateRegistrationData(
            CustomerRegistrationData latestData
    ) {
        if (verificationState.status()
                != CustomerRegistrationVerificationStatus.PENDING) {
            throw new IllegalStateException(
                    "Customer registration data cannot be updated during verification"
            );
        }

        return new CustomerPendingRegistration(
                accountType,
                normalizedEmail,
                latestData,
                verificationState
        );
    }

    public CustomerPendingRegistration withWrongAttempt() {
        return new CustomerPendingRegistration(
                accountType,
                normalizedEmail,
                registrationData,
                verificationState.withWrongAttempt()
        );
    }

    public CustomerPendingRegistration withNewOtp(
            String newOtpHash,
            Instant now
    ) {
        return new CustomerPendingRegistration(
                accountType,
                normalizedEmail,
                registrationData,
                verificationState.withNewOtp(newOtpHash, now)
        );
    }

    public CustomerPendingRegistration beginVerification() {
        return new CustomerPendingRegistration(
                accountType,
                normalizedEmail,
                registrationData,
                verificationState.beginVerification()
        );
    }

    public CustomerPendingRegistration releaseVerificationClaim() {
        return new CustomerPendingRegistration(
                accountType,
                normalizedEmail,
                registrationData,
                verificationState.releaseVerificationClaim()
        );
    }

    private static void requireNormalizedEmail(String normalizedEmail) {
        if (normalizedEmail == null || normalizedEmail.isBlank()) {
            throw new IllegalArgumentException(
                    "Normalized customer registration email must not be blank"
            );
        }

        if (!AccountInputNormalizer.isNormalizedEmail(normalizedEmail)) {
            throw new IllegalArgumentException(
                    "Customer registration email must be normalized"
            );
        }
    }
}
