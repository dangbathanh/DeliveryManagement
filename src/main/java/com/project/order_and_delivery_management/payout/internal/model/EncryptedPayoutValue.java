package com.project.order_and_delivery_management.payout.internal.model;

public record EncryptedPayoutValue(
        String ciphertext,
        String keyId
) {
}