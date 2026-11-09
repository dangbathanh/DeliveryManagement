package com.project.delivery.auth.internal.service;

import com.project.delivery.auth.internal.model.RefreshSessionRevokeResult;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshSessionRedisStore {

    private final StringRedisTemplate redisTemplate;

    @Qualifier("revokeRefreshSessionFamilyRedisScript")
    private final DefaultRedisScript<Long> revokeSessionFamilyScript;

    public RefreshSessionRevokeResult revokeSessionFamily(
            String sessionKey,
            UUID expectedSessionId
    ) {
        validateSessionKey(sessionKey);

        if (expectedSessionId == null) {
            throw new IllegalArgumentException(
                    "Expected session ID must not be null"
            );
        }

        Long result = redisTemplate.execute(
                revokeSessionFamilyScript,
                List.of(sessionKey),
                expectedSessionId.toString()
        );

        if (result == null) {
            throw new IllegalStateException(
                    "Redis refresh session revoke script returned null"
            );
        }

        return switch (result.intValue()) {
            case 1 -> RefreshSessionRevokeResult.DELETED;
            case 0 -> RefreshSessionRevokeResult.NOT_FOUND;
            case -1 -> RefreshSessionRevokeResult.DIFFERENT_SESSION;
            default -> throw new IllegalStateException(
                    "Unexpected refresh session revoke result=" + result
            );
        };
    }

    private void validateSessionKey(String sessionKey) {
        if (sessionKey == null || sessionKey.isBlank()) {
            throw new IllegalArgumentException(
                    "Refresh session key must not be blank"
            );
        }
    }
}
