package com.project.delivery.core.security;

import com.project.delivery.core.constant.AccountType;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenTest {
    private final JwtConfig config = new JwtConfig();

    JwtTokenTest() {
        ReflectionTestUtils.setField(config, "secretKey", "unit-test-signing-key-0123456789abcdef");
        ReflectionTestUtils.setField(config, "accessTokenMinutes", 5L);
        ReflectionTestUtils.setField(config, "refreshTokenDays", 7L);
    }

    @Test
    void parsesSignedAccessClaims() {
        var key = config.jwtSigningKey();
        String token = new JwtTokenGenerator(config, key).generateAccessToken(
                42L, AccountType.ADMIN, Set.of("ADMIN"), Instant.now());

        JwtClaims claims = new JwtTokenParser(key).parseAccessToken(token);

        assertEquals(42L, claims.subjectId());
        assertEquals(AccountType.ADMIN, claims.accountType());
        assertEquals(Set.of("ADMIN"), claims.roles());
    }

    @Test
    void rejectsExpiredAccessToken() {
        var key = config.jwtSigningKey();
        String token = new JwtTokenGenerator(config, key).generateAccessToken(
                42L, AccountType.CUSTOMER, Set.of(), Instant.now().minus(1, ChronoUnit.DAYS));

        assertThrows(ExpiredJwtException.class, () -> new JwtTokenParser(key).parseAccessToken(token));
    }

    @Test
    void rejectsRefreshTokenOnAccessPath() {
        var key = config.jwtSigningKey();
        String token = new JwtTokenGenerator(config, key).generateRefreshToken(
                42L, AccountType.CUSTOMER, UUID.randomUUID(), UUID.randomUUID(), Instant.now());

        assertThrows(JwtException.class, () -> new JwtTokenParser(key).parseAccessToken(token));
    }
}
