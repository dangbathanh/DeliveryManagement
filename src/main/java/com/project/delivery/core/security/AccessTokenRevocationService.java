package com.project.delivery.core.security;

import com.project.delivery.core.config.KeycloakProperties;
import com.project.delivery.core.constant.AccountType;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccessTokenRevocationService {

    private static final String REVOKED = "1";

    private final StringRedisTemplate redisTemplate;
    private final KeycloakProperties keycloakProperties;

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
                String.valueOf(
                        revokedAt.plus(keycloakProperties.getClockSkew()).getEpochSecond()
                ),
                revocationTtl()
        );
    }

    public boolean isRevoked(
            AccountType accountType,
            Long accountId,
            Instant issuedAt
    ) {
        String revokedBefore = redisTemplate.opsForValue().get(
                revokedBeforeKey(accountType, accountId)
        );

        return revokedBefore != null
                && issuedAt.getEpochSecond() <= Long.parseLong(revokedBefore);
    }

    private Duration revocationTtl() {
        return keycloakProperties.getAccessTokenLifespan()
                .plus(keycloakProperties.getClockSkew().multipliedBy(2));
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
