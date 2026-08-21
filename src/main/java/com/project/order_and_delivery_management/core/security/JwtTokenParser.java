package com.project.order_and_delivery_management.core.security;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.constant.JwtTokenType;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.security.Key;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class JwtTokenParser {

    private final Key key;

    public JwtClaims parseAccessToken(String token) {
        Claims claims = parseAllClaims(token);

        requireTokenType(claims, JwtTokenType.ACCESS);

        return new JwtClaims(
                requireSubjectId(claims),
                requireDomain(claims),
                parseRoles(claims),
                requireUuid(claims.getId(), "jti")
        );
    }

    public RefreshTokenClaims parseRefreshToken(String token) {
        Claims claims = parseAllClaims(token);

        requireTokenType(claims, JwtTokenType.REFRESH);

        return new RefreshTokenClaims(
                requireSubjectId(claims),
                requireDomain(claims),
                requireUuid(
                        claims.get("sessionId", String.class),
                        "sessionId"
                ),
                requireUuid(claims.getId(), "jti"),
                requireDate(claims.getIssuedAt(), "iat").toInstant(),
                requireDate(claims.getExpiration(), "exp").toInstant()
        );
    }

    private Claims parseAllClaims(String token) {
        return Jwts.parser()
                .verifyWith((SecretKey) key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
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

    private AuthDomain requireDomain(Claims claims) {
        String value = claims.get("domain", String.class);

        if (value == null) {
            throw new MalformedJwtException(
                    "Missing domain claim"
            );
        }

        try {
            return AuthDomain.valueOf(value);
        } catch (IllegalArgumentException exception) {
            throw new MalformedJwtException(
                    "Invalid domain claim",
                    exception
            );
        }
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

    private Date requireDate(
            Date value,
            String claimName
    ) {
        if (value == null) {
            throw new MalformedJwtException(
                    "Missing " + claimName + " claim"
            );
        }

        return value;
    }
}