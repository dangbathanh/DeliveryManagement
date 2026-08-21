package com.project.order_and_delivery_management.core.security;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.JwtTokenType;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.security.Key;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class JwtTokenGenerator {

    private final JwtConfig jwtConfig;
    private final Key key;

    public String generateAccessToken(
            Long subjectId,
            AuthDomain domain,
            Set<String> roles,
            Instant now
    ) {
        Instant expiresAt = now.plus(
                jwtConfig.getAccessTokenMinutes(),
                ChronoUnit.MINUTES
        );

        var builder = Jwts.builder()
                .subject(subjectId.toString())
                .id(UUID.randomUUID().toString())
                .claim("domain", domain.name())
                .claim("tokenType", JwtTokenType.ACCESS.name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt));

        if (!roles.isEmpty()) {
            builder.claim("roles", roles);
        }

        return builder
                .signWith(key)
                .compact();
    }

    public String generateRefreshToken(
            Long subjectId,
            AuthDomain domain,
            UUID sessionId,
            UUID jti,
            Instant now
    ) {
        Instant expiresAt = now.plus(
                jwtConfig.getRefreshTokenDays(),
                ChronoUnit.DAYS
        );

        return Jwts.builder()
                .subject(subjectId.toString())
                .id(jti.toString())
                .claim("domain", domain.name())
                .claim("tokenType", JwtTokenType.REFRESH.name())
                .claim("sessionId", sessionId.toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(key)
                .compact();
    }
}
