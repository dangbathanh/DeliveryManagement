package com.project.delivery.core.security;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

import static com.project.delivery.core.constant.BaseConstant.OTP_BOUND;

@Component
public class SecureTokenGenerator {

    private final SecureRandom secureRandom = new SecureRandom();

    public String generateSixDigitOtp() {
        return "%06d".formatted(
                secureRandom.nextInt(OTP_BOUND)
        );
    }
}
