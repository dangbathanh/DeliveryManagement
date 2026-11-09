package com.project.delivery.customer.internal.model;

import java.time.Instant;

public record CustomerPasswordResetAuthorization(
        Long customerId,
        String email,
        String passwordHashFingerprint,
        State state,
        Instant issuedAt
) {

    public static CustomerPasswordResetAuthorization available(
            Long customerId,
            String email,
            String passwordHashFingerprint,
            Instant issuedAt
    ) {
        return new CustomerPasswordResetAuthorization(
                customerId,
                email,
                passwordHashFingerprint,
                State.AVAILABLE,
                issuedAt
        );
    }

    public CustomerPasswordResetAuthorization startProcessing() {
        if (state != State.AVAILABLE) {
            throw new IllegalStateException(
                    "Password reset authorization is not available"
            );
        }

        return new CustomerPasswordResetAuthorization(
                customerId,
                email,
                passwordHashFingerprint,
                State.PROCESSING,
                issuedAt
        );
    }

    public enum State {
        AVAILABLE,
        PROCESSING
    }
}
