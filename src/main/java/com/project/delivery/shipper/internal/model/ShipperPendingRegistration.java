package com.project.delivery.shipper.internal.model;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.util.AccountInputNormalizer;

import java.time.Instant;
import java.util.Objects;

public record ShipperPendingRegistration(
        AccountType accountType,
        String normalizedEmail,
        ShipperRegistrationData registrationData,
        ShipperRegistrationVerificationState verificationState
) {

    public ShipperPendingRegistration {
        requireRegistrationAccountType(accountType);
        requireNormalizedEmail(normalizedEmail);

        Objects.requireNonNull(
                registrationData,
                "Registration data must not be null"
        );

        Objects.requireNonNull(
                verificationState,
                "Registration verification state must not be null"
        );

    }

    public static ShipperPendingRegistration start(
            AccountType accountType,
            String normalizedEmail,
            ShipperRegistrationData registrationData,
            String otpHash,
            Instant now
    ) {
        return new ShipperPendingRegistration(
                accountType,
                normalizedEmail,
                registrationData,
                ShipperRegistrationVerificationState.start(
                        otpHash,
                        now
                )
        );
    }

    public ShipperPendingRegistration updateRegistrationData(
            ShipperRegistrationData latestData
    ) {
        if (verificationState.status()
                != ShipperRegistrationVerificationStatus.PENDING) {
            throw new IllegalStateException(
                    "Registration data cannot be updated during verification"
            );
        }

        return new ShipperPendingRegistration(
                accountType,
                normalizedEmail,
                latestData,
                verificationState
        );
    }

    public ShipperPendingRegistration withWrongAttempt() {
        return new ShipperPendingRegistration(
                accountType,
                normalizedEmail,
                registrationData,
                verificationState.withWrongAttempt()
        );
    }

    public ShipperPendingRegistration withNewOtp(
            String newOtpHash,
            Instant now
    ) {
        return new ShipperPendingRegistration(
                accountType,
                normalizedEmail,
                registrationData,
                verificationState.withNewOtp(
                        newOtpHash,
                        now
                )
        );
    }

    public ShipperPendingRegistration beginVerification() {
        return new ShipperPendingRegistration(
                accountType,
                normalizedEmail,
                registrationData,
                verificationState.beginVerification()
        );
    }

    public ShipperPendingRegistration releaseVerificationClaim() {
        return new ShipperPendingRegistration(
                accountType,
                normalizedEmail,
                registrationData,
                verificationState.releaseVerificationClaim()
        );
    }

    private static void requireRegistrationAccountType(
            AccountType accountType
    ) {
        if (accountType != AccountType.SHIPPER) {
            throw new IllegalArgumentException(
                    "Shipper registration account type is required"
            );
        }
    }

    private static void requireNormalizedEmail(
            String normalizedEmail
    ) {
        if (normalizedEmail == null
                || normalizedEmail.isBlank()) {
            throw new IllegalArgumentException(
                    "Normalized registration email must not be blank"
            );
        }

        if (!AccountInputNormalizer.isNormalizedEmail(normalizedEmail)) {
            throw new IllegalArgumentException(
                    "Registration email must be normalized"
            );
        }
    }
}
