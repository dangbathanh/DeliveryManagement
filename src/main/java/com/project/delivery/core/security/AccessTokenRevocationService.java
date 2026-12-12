package com.project.delivery.core.security;

import com.project.delivery.core.constant.AccountType;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccessTokenRevocationService {

    private static final String REVOKED = "1";

    private final StringRedisTemplate redisTemplate;
    private final JwtConfig jwtConfig;

    public void revokeSession(
            AccountType accountType,
            UUID sid
    ) {
        redisTemplate.opsForValue().set(
                revokedSessionKey(accountType, sid),
                REVOKED,
                revocationTtl()
        );
    }

    public void revokeSessions(
            AccountType accountType,
            Collection<UUID> sids
    ) {
        sids.forEach(sid -> revokeSession(accountType, sid));
    }

    public void revokeIssuedBefore(
            AccountType accountType,
            Long accountId,
            Instant revokedAt
    ) {
        redisTemplate.opsForValue().set(
                revokedBeforeKey(accountType, accountId),
                String.valueOf(revokedAt.getEpochSecond()),
                revocationTtl()
        );
    }

    public boolean isRevoked(JwtClaims claims) {
        List<String> values = redisTemplate.opsForValue().multiGet(List.of(
                revokedSessionKey(claims.accountType(), claims.sid()),
                revokedBeforeKey(claims.accountType(), claims.subjectId())
        ));

        if (values == null || values.size() != 2) {
            throw new IllegalStateException(
                    "Redis MGET returned unexpected result for access token revocation"
            );
        }

        if (values.get(0) != null) {
            return true;
        }

        String revokedBefore = values.get(1);

        return revokedBefore != null
                && claims.issuedAt().getEpochSecond() <= Long.parseLong(revokedBefore);
    }

    private Duration revocationTtl() {
        return Duration.ofMinutes(jwtConfig.getAccessTokenMinutes())
                .plusSeconds(jwtConfig.getClockSkewSeconds());
    }

    private static String revokedSessionKey(
            AccountType accountType,
            UUID sid
    ) {
        return segment(accountType) + ":revoked-session:" + sid;
    }

    private static String revokedBeforeKey(
            AccountType accountType,
            Long accountId
    ) {
        return segment(accountType) + ":revoked-before:" + accountId;
    }

    private static String segment(AccountType accountType) {
        return accountType.name().toLowerCase(Locale.ROOT);
    }
}
