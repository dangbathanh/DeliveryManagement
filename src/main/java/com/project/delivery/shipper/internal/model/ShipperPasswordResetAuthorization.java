package com.project.delivery.shipper.internal.model;

import java.time.Instant;

public record ShipperPasswordResetAuthorization(
        Long shipperId,
        String email,
        String passwordHashFingerprint,
        State state,
        Instant issuedAt
) {

    public static ShipperPasswordResetAuthorization available(
            Long shipperId,
            String email,
            String passwordHashFingerprint,
            Instant issuedAt
    ) {
        return new ShipperPasswordResetAuthorization(
                shipperId,
                email,
                passwordHashFingerprint,
                State.AVAILABLE,
                issuedAt
        );
    }

    public ShipperPasswordResetAuthorization startProcessing() {
        if (state != State.AVAILABLE) {
            throw new IllegalStateException(
                    "Shipper password reset authorization is not available"
            );
        }

        return new ShipperPasswordResetAuthorization(
                shipperId,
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
