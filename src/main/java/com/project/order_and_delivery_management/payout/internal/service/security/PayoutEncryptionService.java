package com.project.order_and_delivery_management.payout.internal.service.security;

import com.project.order_and_delivery_management.core.util.AesUtils;
import com.project.order_and_delivery_management.payout.internal.config.PayoutEncryptionProperties;
import com.project.order_and_delivery_management.payout.internal.model.EncryptedPayoutValue;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@ConditionalOnExpression(
        "'${payout.enabled:false}' == 'true'"
                + " or '${refund.enabled:false}' == 'true'"
)
public class PayoutEncryptionService {

    private final PayoutEncryptionProperties properties;

    public EncryptedPayoutValue encrypt(
            String plaintext,
            String context
    ) {
        String keyId = properties.getActiveKeyId();
        String key = requireKey(keyId);

        return new EncryptedPayoutValue(
                AesUtils.encrypt(key, plaintext, context),
                keyId
        );
    }

    public String decrypt(
            String ciphertext,
            String keyId,
            String context
    ) {
        return AesUtils.decrypt(
                requireKey(keyId),
                ciphertext,
                context
        );
    }

    private String requireKey(String keyId) {
        String key = properties.getKeys().get(keyId);

        if (key == null || key.isBlank()) {
            throw new IllegalStateException(
                    "Payout encryption key is unavailable"
            );
        }

        return key;
    }
}