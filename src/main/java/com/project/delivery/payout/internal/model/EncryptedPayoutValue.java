package com.project.delivery.payout.internal.model;

public record EncryptedPayoutValue(
        String ciphertext,
        String keyId
) {
}