package com.project.delivery.auth.internal.service;

import com.project.delivery.auth.internal.model.RefreshTokenSession;
import com.project.delivery.core.model.RedisCompareAndSetResult;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshSessionRedisStore {

    private static final String ANY_JTI = "";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @SuppressWarnings("rawtypes")
    @Qualifier("createRefreshSessionRedisScript")
    private final DefaultRedisScript<List> createScript;

    @Qualifier("compareAndSetRefreshSessionRedisScript")
    private final DefaultRedisScript<Long> compareAndSetScript;

    @Qualifier("deleteRefreshSessionRedisScript")
    private final DefaultRedisScript<Long> deleteScript;

    @Qualifier("revokeAllRefreshSessionsRedisScript")
    private final DefaultRedisScript<Long> revokeAllScript;

    public List<UUID> create(
            String indexKey,
            String sessionKeyPrefix,
            RefreshTokenSession session,
            Duration ttl,
            int maxSessions
    ) {
        List<?> evicted = redisTemplate.execute(
                createScript,
                List.of(indexKey),
                sessionKeyPrefix,
                session.sid().toString(),
                objectMapper.writeValueAsString(session),
                String.valueOf(ttl.toMillis()),
                String.valueOf(session.authenticatedAt().toEpochMilli()),
                String.valueOf(maxSessions)
        );

        if (evicted == null) {
            throw new IllegalStateException(
                    "Redis refresh session script returned null"
            );
        }

        return evicted.stream()
                .map(member -> UUID.fromString(String.valueOf(member)))
                .toList();
    }

    public RedisCompareAndSetResult compareAndSet(
            String sessionKey,
            String indexKey,
            UUID expectedJti,
            RefreshTokenSession newSession,
            Duration ttl
    ) {
        Long result = redisTemplate.execute(
                compareAndSetScript,
                List.of(sessionKey, indexKey),
                expectedJti.toString(),
                objectMapper.writeValueAsString(newSession),
                String.valueOf(ttl.toMillis()),
                String.valueOf(newSession.authenticatedAt().toEpochMilli()),
                newSession.sid().toString()
        );

        return switch (requireResult(result)) {
            case 1 -> RedisCompareAndSetResult.UPDATED;
            case 0 -> RedisCompareAndSetResult.NOT_FOUND;
            case -1 -> RedisCompareAndSetResult.MISMATCH;
            default -> throw unexpectedResult(result);
        };
    }

    public boolean deleteIfJtiMatches(
            String sessionKey,
            String indexKey,
            UUID sid,
            UUID jti
    ) {
        return delete(sessionKey, indexKey, sid, jti.toString());
    }

    public boolean delete(
            String sessionKey,
            String indexKey,
            UUID sid
    ) {
        return delete(sessionKey, indexKey, sid, ANY_JTI);
    }

    public int deleteAll(
            String indexKey,
            String sessionKeyPrefix
    ) {
        Long deleted = redisTemplate.execute(
                revokeAllScript,
                List.of(indexKey),
                sessionKeyPrefix
        );

        return requireResult(deleted);
    }

    private boolean delete(
            String sessionKey,
            String indexKey,
            UUID sid,
            String expectedJti
    ) {
        Long result = redisTemplate.execute(
                deleteScript,
                List.of(sessionKey, indexKey),
                sid.toString(),
                expectedJti
        );

        return switch (requireResult(result)) {
            case 1 -> true;
            case 0 -> false;
            default -> throw unexpectedResult(result);
        };
    }

    private int requireResult(Long result) {
        if (result == null) {
            throw new IllegalStateException(
                    "Redis refresh session script returned null"
            );
        }

        return result.intValue();
    }

    private IllegalStateException unexpectedResult(Long result) {
        return new IllegalStateException(
                "Unexpected Redis refresh session script result=" + result
        );
    }
}
