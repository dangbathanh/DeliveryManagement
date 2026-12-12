package com.project.delivery.core.security;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.JwtTokenType;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.Jwts;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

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
            AccountType domain,
            Set<String> roles,
            UUID sid,
            Instant now
    ) {
        Instant expiresAt = now.plus(
                jwtConfig.getAccessTokenMinutes(),
                ChronoUnit.MINUTES
        );

        JwtBuilder builder = baseBuilder(
                subjectId,
                domain,
                JwtTokenType.ACCESS,
                UUID.randomUUID(),
                now,
                expiresAt
        );

        builder.claim("sid", sid.toString());

        if (!roles.isEmpty()) {
            builder.claim("roles", roles);
        }

        return builder
                .signWith(key)
                .compact();
    }

    public String generateRefreshToken(
            Long subjectId,
            AccountType domain,
            UUID sid,
            UUID jti,
            Instant now
    ) {
        Instant expiresAt = now.plus(
                jwtConfig.getRefreshTokenDays(),
                ChronoUnit.DAYS
        );

        return baseBuilder(
                subjectId,
                domain,
                JwtTokenType.REFRESH,
                jti,
                now,
                expiresAt
        )
                .claim("sid", sid.toString())
                .signWith(key)
                .compact();
    }

    private JwtBuilder baseBuilder(
            Long subjectId,
            AccountType domain,
            JwtTokenType tokenType,
            UUID jti,
            Instant issuedAt,
            Instant expiresAt
    ) {
        return Jwts.builder()
                .issuer(jwtConfig.getIssuer())
                .audience().add(jwtConfig.getAudience()).and()
                .subject(subjectId.toString())
                .id(jti.toString())
                .claim("accountType", domain.name())
                .claim("tokenType", tokenType.name())
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiresAt));
    }
}
