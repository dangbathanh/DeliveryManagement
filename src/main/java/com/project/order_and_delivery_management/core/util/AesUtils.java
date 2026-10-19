package com.project.order_and_delivery_management.core.util;

import lombok.experimental.UtilityClass;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

@UtilityClass
public class AesUtils {

    private static final String AES_GCM_TRANSFORMATION =
            "AES/GCM/NoPadding";

    private static final int IV_LENGTH_BYTES = 12;
    private static final int TAG_LENGTH_BITS = 128;

    private static final SecureRandom SECURE_RANDOM =
            new SecureRandom();

    public static String encrypt(
            String base64Key,
            String value
    ) {
        return encrypt(base64Key, value, null);
    }

    public static String encrypt(
            String base64Key,
            String value,
            String additionalAuthenticatedData
    ) {
        requireValue(value);

        try {
            byte[] iv = new byte[IV_LENGTH_BYTES];
            SECURE_RANDOM.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(
                    AES_GCM_TRANSFORMATION
            );

            cipher.init(
                    Cipher.ENCRYPT_MODE,
                    decodeKey(base64Key),
                    new GCMParameterSpec(TAG_LENGTH_BITS, iv)
            );

            applyAdditionalAuthenticatedData(
                    cipher,
                    additionalAuthenticatedData
            );

            byte[] ciphertext = cipher.doFinal(
                    value.getBytes(StandardCharsets.UTF_8)
            );

            byte[] envelope = new byte[
                    iv.length + ciphertext.length
                    ];

            System.arraycopy(
                    iv,
                    0,
                    envelope,
                    0,
                    iv.length
            );

            System.arraycopy(
                    ciphertext,
                    0,
                    envelope,
                    iv.length,
                    ciphertext.length
            );

            return Base64.getEncoder().encodeToString(envelope);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException(
                    "Unable to encrypt sensitive data",
                    exception
            );
        }
    }

    public static String decrypt(
            String base64Key,
            String encryptedBase64
    ) {
        return decrypt(base64Key, encryptedBase64, null);
    }

    public static String decrypt(
            String base64Key,
            String encryptedBase64,
            String additionalAuthenticatedData
    ) {
        if (encryptedBase64 == null
                || encryptedBase64.isBlank()) {
            throw new IllegalArgumentException(
                    "Encrypted value is required"
            );
        }

        try {
            byte[] envelope = Base64.getDecoder().decode(
                    encryptedBase64
            );

            if (envelope.length <= IV_LENGTH_BYTES) {
                throw new IllegalArgumentException(
                        "Encrypted value is invalid"
                );
            }

            byte[] iv = Arrays.copyOfRange(
                    envelope,
                    0,
                    IV_LENGTH_BYTES
            );

            byte[] ciphertext = Arrays.copyOfRange(
                    envelope,
                    IV_LENGTH_BYTES,
                    envelope.length
            );

            Cipher cipher = Cipher.getInstance(
                    AES_GCM_TRANSFORMATION
            );

            cipher.init(
                    Cipher.DECRYPT_MODE,
                    decodeKey(base64Key),
                    new GCMParameterSpec(TAG_LENGTH_BITS, iv)
            );

            applyAdditionalAuthenticatedData(
                    cipher,
                    additionalAuthenticatedData
            );

            byte[] plaintext = cipher.doFinal(ciphertext);

            return new String(
                    plaintext,
                    StandardCharsets.UTF_8
            );
        } catch (GeneralSecurityException
                 | IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "Unable to decrypt sensitive data",
                    exception
            );
        }
    }

    private static SecretKeySpec decodeKey(String base64Key) {
        if (base64Key == null || base64Key.isBlank()) {
            throw new IllegalArgumentException(
                    "AES key is required"
            );
        }

        byte[] keyBytes = Base64.getDecoder().decode(base64Key);

        if (keyBytes.length != 16
                && keyBytes.length != 24
                && keyBytes.length != 32) {
            throw new IllegalArgumentException(
                    "AES key must contain 16, 24 or 32 bytes"
            );
        }

        return new SecretKeySpec(keyBytes, "AES");
    }

    private static void requireValue(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Value to encrypt is required"
            );
        }
    }

    private static void applyAdditionalAuthenticatedData(
            Cipher cipher,
            String additionalAuthenticatedData
    ) {
        if (additionalAuthenticatedData == null
                || additionalAuthenticatedData.isBlank()) {
            return;
        }

        cipher.updateAAD(
                additionalAuthenticatedData.getBytes(
                        StandardCharsets.UTF_8
                )
        );
    }
}