package com.project.delivery.core.security;

import io.jsonwebtoken.security.Keys;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.security.Key;

@Configuration
@Getter
public class JwtConfig {
    @Value("${app.jwt.secret-key}")
    private String secretKey;
    @Value("${app.jwt.issuer}")
    private String issuer;
    @Value("${app.jwt.audience}")
    private String audience;
    @Value("${app.jwt.access-token-expiration-minutes}")
    private long accessTokenMinutes;
    @Value("${app.jwt.refresh-token-expiration-days}")
    private long refreshTokenDays;
    @Value("${app.jwt.clock-skew-seconds}")
    private long clockSkewSeconds;

    @Bean
    public Key jwtSigningKey() {
        return Keys.hmacShaKeyFor(secretKey.getBytes());
    }
}
