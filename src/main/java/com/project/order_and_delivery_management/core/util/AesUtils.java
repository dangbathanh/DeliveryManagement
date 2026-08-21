package com.project.order_and_delivery_management.core.util;

import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

@Slf4j
@UtilityClass
public class AesUtils {

    private static final int IV_LENGTH_BYTE = 12;
    private static final int TAG_LENGTH_BIT = 128;

    /**
     * Mã hóa dữ liệu (Tự động sinh IV và găm vào đầu chuỗi kết quả)
     */
    public static String encrypt(String base64Key, String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            byte[] iv = new byte[IV_LENGTH_BYTE];
            SecureRandom.getInstanceStrong().nextBytes(iv);

            SecretKeySpec secretKeySpec = new SecretKeySpec(Base64.getDecoder().decode(base64Key), "AES");
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            GCMParameterSpec ivSpec = new GCMParameterSpec(TAG_LENGTH_BIT, iv);
            cipher.init(Cipher.ENCRYPT_MODE, secretKeySpec, ivSpec);

            byte[] encryptedBytes = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));

            byte[] combinedBytes = new byte[iv.length + encryptedBytes.length];
            System.arraycopy(iv, 0, combinedBytes, 0, iv.length);
            System.arraycopy(encryptedBytes, 0, combinedBytes, iv.length, encryptedBytes.length);

            return Base64.getEncoder().encodeToString(combinedBytes);
        } catch (Exception e) {
            log.error("AES Encryption failed: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.ENCRYPTION_ERROR);
        }
    }

    /**
     * Giải mã dữ liệu (Tự động bóc tách IV từ đầu chuỗi)
     */
    public static String decrypt(String base64Key, String encryptedBase64) {
        if (!StringUtils.hasText(encryptedBase64)) {
            return null;
        }
        try {
            byte[] combinedBytes = Base64.getDecoder().decode(encryptedBase64);

            byte[] iv = new byte[IV_LENGTH_BYTE];
            System.arraycopy(combinedBytes, 0, iv, 0, iv.length);

            int encryptedBytesLength = combinedBytes.length - IV_LENGTH_BYTE;
            byte[] encryptedBytes = new byte[encryptedBytesLength];
            System.arraycopy(combinedBytes, IV_LENGTH_BYTE, encryptedBytes, 0, encryptedBytesLength);

            // 4. Khởi tạo cấu hình giải mã
            SecretKeySpec secretKeySpec = new SecretKeySpec(Base64.getDecoder().decode(base64Key), "AES");
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            GCMParameterSpec ivSpec = new GCMParameterSpec(TAG_LENGTH_BIT, iv);
            cipher.init(Cipher.DECRYPT_MODE, secretKeySpec, ivSpec);

            byte[] originalBytes = cipher.doFinal(encryptedBytes);
            return new String(originalBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("AES Decryption failed: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.DECRYPTION_ERROR);
        }
    }
}
