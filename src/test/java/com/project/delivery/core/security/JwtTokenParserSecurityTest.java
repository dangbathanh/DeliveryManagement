package com.project.delivery.core.security;

import com.project.delivery.core.constant.AccountType;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.IncorrectClaimException;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.MissingClaimException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Date;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtTokenParserSecurityTest {

    private static final String ISSUER = JwtTestConfigs.ISSUER;
    private static final String AUDIENCE = JwtTestConfigs.AUDIENCE;

    private final JwtConfig config = JwtTestConfigs.jwtConfig();
    private final Key key = config.jwtSigningKey();
    private final JwtTokenGenerator generator = new JwtTokenGenerator(config, key);
    private final JwtTokenParser parser = new JwtTokenParser(config, key);

    @Test
    void acceptsBaselineToken() {
        JwtClaims claims = parser.parseAccessToken(baseline().signWith(key).compact());

        assertEquals(42L, claims.subjectId());
        assertEquals(AccountType.CUSTOMER, claims.accountType());
    }

    @Test
    void rejectsUnsignedAlgNoneToken() {
        String unsigned = baseline().compact();

        assertThrows(UnsupportedJwtException.class, () -> parser.parseAccessToken(unsigned));
    }

    @Test
    void rejectsTamperedPayload() {
        String token = generator.generateAccessToken(42L, AccountType.CUSTOMER, Set.of(), UUID.randomUUID(), Instant.now());
        String[] parts = token.split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        String forgedPayload = payload.replace("\"sub\":\"42\"", "\"sub\":\"43\"");
        String forged = parts[0] + "."
                + Base64.getUrlEncoder().withoutPadding()
                .encodeToString(forgedPayload.getBytes(StandardCharsets.UTF_8))
                + "." + parts[2];

        assertThrows(SignatureException.class, () -> parser.parseAccessToken(forged));
    }

    @Test
    void rejectsTokenSignedWithAnotherKey() {
        Key otherKey = Keys.hmacShaKeyFor(
                "another-signing-key-0123456789abcdef".getBytes(StandardCharsets.UTF_8));
        String token = baseline().signWith(otherKey).compact();

        assertThrows(SignatureException.class, () -> parser.parseAccessToken(token));
    }

    @Test
    void rejectsTokenWithoutExpiration() {
        String token = baseline().expiration(null).signWith(key).compact();

        assertThrows(MalformedJwtException.class, () -> parser.parseAccessToken(token));
    }

    @Test
    void rejectsWrongIssuer() {
        String token = baseline().issuer("someone-else").signWith(key).compact();

        assertThrows(IncorrectClaimException.class, () -> parser.parseAccessToken(token));
    }

    @Test
    void rejectsMissingAudience() {
        String token = Jwts.builder()
                .issuer(ISSUER)
                .subject("42")
                .id(UUID.randomUUID().toString())
                .claim("accountType", "CUSTOMER")
                .claim("tokenType", "ACCESS")
                .expiration(Date.from(Instant.now().plus(5, ChronoUnit.MINUTES)))
                .signWith(key)
                .compact();

        assertThrows(MissingClaimException.class, () -> parser.parseAccessToken(token));
    }

    @Test
    void rejectsWrongAudience() {
        String token = Jwts.builder()
                .issuer(ISSUER)
                .audience().add("other-service").and()
                .subject("42")
                .id(UUID.randomUUID().toString())
                .claim("accountType", "CUSTOMER")
                .claim("tokenType", "ACCESS")
                .expiration(Date.from(Instant.now().plus(5, ChronoUnit.MINUTES)))
                .signWith(key)
                .compact();

        assertThrows(IncorrectClaimException.class, () -> parser.parseAccessToken(token));
    }

    @Test
    void acceptsTokenExpiredWithinClockSkew() {
        Instant expiredTenSecondsAgo = Instant.now().minusSeconds(10);
        String token = baseline().expiration(Date.from(expiredTenSecondsAgo)).signWith(key).compact();

        assertEquals(42L, parser.parseAccessToken(token).subjectId());
    }

    @Test
    void rejectsTokenExpiredBeyondClockSkew() {
        Instant expiredOneMinuteAgo = Instant.now().minusSeconds(60);
        String token = baseline().expiration(Date.from(expiredOneMinuteAgo)).signWith(key).compact();

        assertThrows(ExpiredJwtException.class, () -> parser.parseAccessToken(token));
    }

    @Test
    void rejectsAccessTokenOnRefreshPath() {
        String accessToken = generator.generateAccessToken(42L, AccountType.CUSTOMER, Set.of(), UUID.randomUUID(), Instant.now());

        assertThrows(MalformedJwtException.class, () -> parser.parseRefreshToken(accessToken));
    }

    @Test
    void parsesSidAndJtiOfRefreshToken() {
        UUID sid = UUID.randomUUID();
        UUID jti = UUID.randomUUID();
        String token = generator.generateRefreshToken(42L, AccountType.CUSTOMER, sid, jti, Instant.now());

        RefreshTokenClaims claims = parser.parseRefreshToken(token);

        assertEquals(sid, claims.sid());
        assertEquals(jti, claims.jti());
    }

    @Test
    void rejectsRefreshTokenWithoutSid() {
        String token = baseline()
                .claim("tokenType", "REFRESH")
                .claim("sid", null)
                .signWith(key)
                .compact();

        assertThrows(MalformedJwtException.class, () -> parser.parseRefreshToken(token));
    }

    @Test
    void rejectsRefreshTokenWithNonUuidSid() {
        String token = baseline()
                .claim("tokenType", "REFRESH")
                .claim("sid", "not-a-uuid")
                .signWith(key)
                .compact();

        assertThrows(MalformedJwtException.class, () -> parser.parseRefreshToken(token));
    }

    @Test
    void parsesSidAndIssuedAtOfAccessToken() {
        UUID sid = UUID.randomUUID();
        Instant now = Instant.now();
        String token = generator.generateAccessToken(42L, AccountType.CUSTOMER, Set.of(), sid, now);

        JwtClaims claims = parser.parseAccessToken(token);

        assertEquals(sid, claims.sid());
        assertEquals(now.getEpochSecond(), claims.issuedAt().getEpochSecond());
    }

    @Test
    void rejectsAccessTokenWithoutSid() {
        String token = baseline().claim("sid", null).signWith(key).compact();

        assertThrows(MalformedJwtException.class, () -> parser.parseAccessToken(token));
    }

    @Test
    void rejectsAccessTokenWithoutIssuedAt() {
        String token = baseline().issuedAt(null).signWith(key).compact();

        assertThrows(MalformedJwtException.class, () -> parser.parseAccessToken(token));
    }

    @Test
    void rejectsUnknownAccountType() {
        String token = baseline().claim("accountType", "ROOT").signWith(key).compact();

        assertThrows(MalformedJwtException.class, () -> parser.parseAccessToken(token));
    }

    @Test
    void rejectsNonNumericSubject() {
        String token = baseline().subject("admin").signWith(key).compact();

        assertThrows(MalformedJwtException.class, () -> parser.parseAccessToken(token));
    }

    private JwtBuilder baseline() {
        Instant now = Instant.now();

        return Jwts.builder()
                .issuer(ISSUER)
                .audience().add(AUDIENCE).and()
                .subject("42")
                .id(UUID.randomUUID().toString())
                .claim("accountType", "CUSTOMER")
                .claim("sid", UUID.randomUUID().toString())
                .claim("tokenType", "ACCESS")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(5, ChronoUnit.MINUTES)));
    }
}
