package com.project.delivery.core.security;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.JwtTokenType;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.security.Key;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Component
public class JwtTokenParser {

    private final JwtParser jwtParser;

    public JwtTokenParser(JwtConfig jwtConfig, Key key) {
        this.jwtParser = Jwts.parser()
                .verifyWith((SecretKey) key)
                .requireIssuer(jwtConfig.getIssuer())
                .requireAudience(jwtConfig.getAudience())
                .clockSkewSeconds(jwtConfig.getClockSkewSeconds())
                .build();
    }

    public JwtClaims parseAccessToken(String token) {
        Claims claims = parseAllClaims(token);

        requireTokenType(claims, JwtTokenType.ACCESS);

        return new JwtClaims(
                requireSubjectId(claims),
                requireAccountType(claims),
                parseRoles(claims),
                requireUuid(claims.get("sid", String.class), "sid"),
                requireUuid(claims.getId(), "jti"),
                requireIssuedAt(claims)
        );
    }

    public RefreshTokenClaims parseRefreshToken(String token) {
        Claims claims = parseAllClaims(token);

        requireTokenType(claims, JwtTokenType.REFRESH);

        return new RefreshTokenClaims(
                requireSubjectId(claims),
                requireAccountType(claims),
                requireUuid(claims.get("sid", String.class), "sid"),
                requireUuid(claims.getId(), "jti")
        );
    }

    private Claims parseAllClaims(String token) {
        Claims claims = jwtParser
                .parseSignedClaims(token)
                .getPayload();

        if (claims.getExpiration() == null) {
            throw new MalformedJwtException("Missing exp claim");
        }

        return claims;
    }

    private void requireTokenType(
            Claims claims,
            JwtTokenType expectedType
    ) {
        String value = claims.get("tokenType", String.class);

        if (value == null) {
            throw new MalformedJwtException(
                    "Missing tokenType claim"
            );
        }

        final JwtTokenType actualType;

        try {
            actualType = JwtTokenType.valueOf(value);
        } catch (IllegalArgumentException exception) {
            throw new MalformedJwtException(
                    "Invalid tokenType claim",
                    exception
            );
        }

        if (actualType != expectedType) {
            throw new MalformedJwtException(
                    "Expected " + expectedType + " token"
            );
        }
    }

    private Long requireSubjectId(Claims claims) {
        String subject = claims.getSubject();

        if (subject == null || subject.isBlank()) {
            throw new MalformedJwtException(
                    "Missing subject claim"
            );
        }

        try {
            return Long.valueOf(subject);
        } catch (NumberFormatException exception) {
            throw new MalformedJwtException(
                    "Invalid subject claim",
                    exception
            );
        }
    }

    private AccountType requireAccountType(Claims claims) {
        String value = claims.get("accountType", String.class);

        if (value == null) {
            throw new MalformedJwtException(
                    "Missing accountType claim"
            );
        }

        try {
            return AccountType.valueOf(value);
        } catch (IllegalArgumentException exception) {
            throw new MalformedJwtException(
                    "Invalid accountType claim",
                    exception
            );
        }
    }

    private Instant requireIssuedAt(Claims claims) {
        if (claims.getIssuedAt() == null) {
            throw new MalformedJwtException(
                    "Missing iat claim"
            );
        }

        return claims.getIssuedAt().toInstant();
    }

    private Set<String> parseRoles(Claims claims) {
        Object value = claims.get("roles");

        if (!(value instanceof Collection<?> collection)) {
            return Set.of();
        }

        return collection.stream()
                .map(String::valueOf)
                .collect(Collectors.toUnmodifiableSet());
    }

    private UUID requireUuid(
            String value,
            String claimName
    ) {
        if (value == null || value.isBlank()) {
            throw new MalformedJwtException(
                    "Missing " + claimName + " claim"
            );
        }

        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            throw new MalformedJwtException(
                    "Invalid " + claimName + " claim",
                    exception
            );
        }
    }
}
