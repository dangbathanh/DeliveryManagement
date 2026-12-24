package com.project.delivery.core.security;

import com.project.delivery.core.config.KeycloakProperties;
import com.project.delivery.core.constant.AccountType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KeycloakAuthenticationManagerTest {

    private static final long ACCOUNT_ID = 42L;

    @Mock
    private AccessTokenRevocationService accessTokenRevocationService;

    private KeycloakTestIssuer issuer;
    private KeycloakAuthenticationManager authenticationManager;

    @BeforeEach
    void setUp() {
        issuer = KeycloakTestIssuer.start();

        KeycloakProperties properties = new KeycloakProperties();
        properties.setBaseUrl(issuer.baseUrl());
        properties.setAudience(KeycloakTestIssuer.AUDIENCE);
        properties.setClockSkew(Duration.ofSeconds(30));
        properties.setAccessTokenLifespan(Duration.ofMinutes(5));
        properties.setRealms(issuer.realms());

        authenticationManager = new KeycloakAuthenticationManager(
                properties,
                new KeycloakJwtDecoderFactory(properties),
                accessTokenRevocationService
        );
    }

    @AfterEach
    void tearDown() {
        issuer.stop();
    }

    @ParameterizedTest
    @EnumSource(AccountType.class)
    void authenticate_whenTokenIsValid_derivesAccountTypeFromIssuer(AccountType accountType) {
        Authentication result = authenticate(issuer.accessToken(accountType, ACCOUNT_ID));

        AppPrincipal principal = (AppPrincipal) result.getPrincipal();
        assertAll(
                () -> assertEquals(ACCOUNT_ID, principal.subjectId()),
                () -> assertEquals(accountType, principal.accountType()),
                () -> assertEquals(Set.of(accountType.accountAuthority()), authorities(result))
        );
    }

    @Test
    void authenticate_whenAdminHasRealmRoles_keepsOnlyKnownRoles() {
        Authentication result = authenticate(issuer.accessToken(
                AccountType.ADMIN, ACCOUNT_ID, "ADMIN", "MANAGER", "offline_access"
        ));

        assertEquals(
                Set.of(AccountType.ADMIN.accountAuthority(), "ROLE_ADMIN", "ROLE_MANAGER"),
                authorities(result)
        );
    }

    @Test
    void authenticate_whenCustomerTokenHasAdminRole_ignoresRole() {
        Authentication result = authenticate(issuer.accessToken(
                AccountType.CUSTOMER, ACCOUNT_ID, "ADMIN"
        ));

        assertEquals(Set.of(AccountType.CUSTOMER.accountAuthority()), authorities(result));
    }

    @Test
    void authenticate_whenTokenClaimsAnotherAccountType_ignoresClaim() {
        String token = issuer.sign(
                AccountType.CUSTOMER,
                issuer.claims(AccountType.CUSTOMER, ACCOUNT_ID)
                        .claim("accountType", "ADMIN")
                        .build()
        );

        AppPrincipal principal = (AppPrincipal) authenticate(token).getPrincipal();
        assertEquals(AccountType.CUSTOMER, principal.accountType());
    }

    @Test
    void authenticate_whenTokenIsSignedByAnotherRealm_rejectsToken() {
        String token = issuer.sign(
                AccountType.CUSTOMER,
                issuer.claims(AccountType.ADMIN, ACCOUNT_ID, "ADMIN").build()
        );

        assertRejected(InvalidBearerTokenException.class, token);
    }

    @Test
    void authenticate_whenIssuerIsUnknown_rejectsToken() {
        String token = issuer.sign(
                AccountType.CUSTOMER,
                issuer.claims(AccountType.CUSTOMER, ACCOUNT_ID)
                        .issuer(issuer.baseUrl() + "/realms/other")
                        .build()
        );

        assertRejected(InvalidBearerTokenException.class, token);
    }

    @Test
    void authenticate_whenAudienceIsWrong_rejectsToken() {
        String token = issuer.sign(
                AccountType.CUSTOMER,
                issuer.claims(AccountType.CUSTOMER, ACCOUNT_ID).audience("account").build()
        );

        assertRejected(InvalidBearerTokenException.class, token);
    }

    @Test
    void authenticate_whenAccountIdIsMissing_rejectsToken() {
        String token = issuer.sign(
                AccountType.CUSTOMER,
                issuer.claims(AccountType.CUSTOMER, ACCOUNT_ID).claim("account_id", null).build()
        );

        assertRejected(InvalidBearerTokenException.class, token);
    }

    @Test
    void authenticate_whenAccountIdIsText_rejectsToken() {
        String token = issuer.sign(
                AccountType.CUSTOMER,
                issuer.claims(AccountType.CUSTOMER, ACCOUNT_ID).claim("account_id", "42").build()
        );

        assertRejected(InvalidBearerTokenException.class, token);
    }

    @Test
    void authenticate_whenTokenIsExpired_throwsCredentialsExpired() {
        Instant now = Instant.now();
        String token = issuer.sign(
                AccountType.CUSTOMER,
                issuer.claims(AccountType.CUSTOMER, ACCOUNT_ID)
                        .issueTime(Date.from(now.minusSeconds(600)))
                        .expirationTime(Date.from(now.minusSeconds(120)))
                        .build()
        );

        assertRejected(CredentialsExpiredException.class, token);
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "a.b.c", "e30.e30.e30"})
    void authenticate_whenTokenIsMalformed_rejectsToken(String token) {
        assertRejected(InvalidBearerTokenException.class, token);
    }

    @Test
    void authenticate_whenTokenIsRevoked_rejectsToken() {
        when(accessTokenRevocationService.isRevoked(
                eq(AccountType.SHIPPER), eq(ACCOUNT_ID), any(Instant.class)
        )).thenReturn(true);

        assertRejected(
                InvalidBearerTokenException.class,
                issuer.accessToken(AccountType.SHIPPER, ACCOUNT_ID)
        );
    }

    @Test
    void authenticate_whenRedisIsUnavailable_failsClosed() {
        when(accessTokenRevocationService.isRevoked(
                eq(AccountType.CUSTOMER), eq(ACCOUNT_ID), any(Instant.class)
        )).thenThrow(new RedisConnectionFailureException("Redis is down"));

        assertRejected(
                AuthenticationServiceException.class,
                issuer.accessToken(AccountType.CUSTOMER, ACCOUNT_ID)
        );
    }

    @Test
    void authenticate_whenSigningKeysAreUnavailable_failsClosed() {
        String token = issuer.accessToken(AccountType.CUSTOMER, ACCOUNT_ID);
        issuer.stop();

        assertRejected(AuthenticationServiceException.class, token);
    }

    private Authentication authenticate(String token) {
        return authenticationManager.authenticate(new BearerTokenAuthenticationToken(token));
    }

    private void assertRejected(
            Class<? extends AuthenticationException> expectedType,
            String token
    ) {
        assertEquals(
                expectedType,
                assertThrows(AuthenticationException.class, () -> authenticate(token)).getClass()
        );
    }

    private Set<String> authorities(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
    }
}
