package com.project.delivery.core.security;

import com.project.delivery.core.config.KeycloakProperties;
import com.project.delivery.core.constant.AccountType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccessTokenRevocationServiceTest {

    private static final String KEY = "customer:revoked-before:42";
    private static final Instant REVOKED_AT = Instant.ofEpochSecond(1_800_000_000L);

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private AccessTokenRevocationService service;

    @BeforeEach
    void setUp() {
        KeycloakProperties properties = new KeycloakProperties();
        properties.setClockSkew(Duration.ofSeconds(30));
        properties.setAccessTokenLifespan(Duration.ofMinutes(5));

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        service = new AccessTokenRevocationService(redisTemplate, properties);
    }

    @Test
    void revokeIssuedBefore_storesSkewedMarkerThatOutlivesAccessTokens() {
        service.revokeIssuedBefore(AccountType.CUSTOMER, 42L, REVOKED_AT);

        verify(valueOperations).set(KEY, "1800000030", Duration.ofMinutes(6));
    }

    @Test
    void isRevoked_whenMarkerExists_comparesIssuedAt() {
        when(valueOperations.get(KEY)).thenReturn("1800000030");

        assertAll(
                () -> assertTrue(isRevoked(REVOKED_AT)),
                () -> assertTrue(isRevoked(REVOKED_AT.plusSeconds(30))),
                () -> assertFalse(isRevoked(REVOKED_AT.plusSeconds(31)))
        );
    }

    @Test
    void isRevoked_whenMarkerIsMissing_returnsFalse() {
        assertFalse(isRevoked(REVOKED_AT));
    }

    private boolean isRevoked(Instant issuedAt) {
        return service.isRevoked(AccountType.CUSTOMER, 42L, issuedAt);
    }
}
