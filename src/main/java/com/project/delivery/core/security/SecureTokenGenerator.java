package com.project.delivery.core.security;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Base64;

import static com.project.delivery.core.constant.BaseConstant.OTP_BOUND;

@Component
public class SecureTokenGenerator {

    private final SecureRandom secureRandom = new SecureRandom();

    public String generateSixDigitOtp() {
        return "%06d".formatted(
                secureRandom.nextInt(OTP_BOUND)
        );
    }

    public String generateUrlSafeToken(int byteLength) {
        if (byteLength <= 0) {
            throw new IllegalArgumentException(
                    "Token byte length must be positive"
            );
        }

        byte[] bytes = new byte[byteLength];
        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }
}
