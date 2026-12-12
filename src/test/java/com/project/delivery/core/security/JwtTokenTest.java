package com.project.delivery.core.security;

import com.project.delivery.core.constant.AccountType;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenTest {
    private final JwtConfig config = JwtTestConfigs.jwtConfig();
    private final java.security.Key key = config.jwtSigningKey();
    private final JwtTokenGenerator generator = new JwtTokenGenerator(config, key);
    private final JwtTokenParser parser = new JwtTokenParser(config, key);

    @Test
    void parsesSignedAccessClaims() {
        String token = generator.generateAccessToken(
                42L, AccountType.ADMIN, Set.of("ADMIN"), UUID.randomUUID(), Instant.now());

        JwtClaims claims = parser.parseAccessToken(token);

        assertEquals(42L, claims.subjectId());
        assertEquals(AccountType.ADMIN, claims.accountType());
        assertEquals(Set.of("ADMIN"), claims.roles());
    }

    @Test
    void rejectsExpiredAccessToken() {
        String token = generator.generateAccessToken(
                42L, AccountType.CUSTOMER, Set.of(), UUID.randomUUID(), Instant.now().minus(1, ChronoUnit.DAYS));

        assertThrows(ExpiredJwtException.class, () -> parser.parseAccessToken(token));
    }

    @Test
    void rejectsRefreshTokenOnAccessPath() {
        String token = generator.generateRefreshToken(
                42L, AccountType.CUSTOMER, UUID.randomUUID(), UUID.randomUUID(), Instant.now());

        assertThrows(JwtException.class, () -> parser.parseAccessToken(token));
    }
}
