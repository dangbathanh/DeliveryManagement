package com.project.delivery.core.security;

import org.springframework.test.util.ReflectionTestUtils;

public final class JwtTestConfigs {

    public static final String ISSUER = "delivery-api";
    public static final String AUDIENCE = "delivery-api";

    private JwtTestConfigs() {
    }

    public static JwtConfig jwtConfig() {
        JwtConfig config = new JwtConfig();
        ReflectionTestUtils.setField(config, "secretKey", "unit-test-signing-key-0123456789abcdef");
        ReflectionTestUtils.setField(config, "issuer", ISSUER);
        ReflectionTestUtils.setField(config, "audience", AUDIENCE);
        ReflectionTestUtils.setField(config, "accessTokenMinutes", 15L);
        ReflectionTestUtils.setField(config, "refreshTokenDays", 7L);
        ReflectionTestUtils.setField(config, "clockSkewSeconds", 30L);
        return config;
    }
}
