package com.project.delivery.core.security;

import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.JWTParser;
import com.project.delivery.core.config.KeycloakProperties;
import com.project.delivery.core.constant.AccountType;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.DataAccessException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.authentication.ProviderNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.stereotype.Component;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Primary
@Component
public class KeycloakAuthenticationManager implements AuthenticationManager {

    private static final String REALM_ACCESS_CLAIM = "realm_access";
    private static final String ROLES_CLAIM = "roles";
    private static final Set<String> ADMIN_ROLES = Set.of("ADMIN", "MANAGER");

    private final Map<String, AccountType> accountTypesByIssuer = new HashMap<>();
    private final Map<AccountType, JwtDecoder> jwtDecoders = new EnumMap<>(AccountType.class);
    private final AccessTokenRevocationService accessTokenRevocationService;

    public KeycloakAuthenticationManager(
            KeycloakProperties properties,
            KeycloakJwtDecoderFactory jwtDecoderFactory,
            AccessTokenRevocationService accessTokenRevocationService
    ) {
        this.accessTokenRevocationService = accessTokenRevocationService;

        for (AccountType accountType : AccountType.values()) {
            accountTypesByIssuer.put(properties.issuer(accountType), accountType);
            jwtDecoders.put(accountType, jwtDecoderFactory.create(accountType));
        }
    }

    @Override
    public Authentication authenticate(Authentication authentication) {
        if (!(authentication instanceof BearerTokenAuthenticationToken bearerToken)) {
            throw new ProviderNotFoundException("Only Bearer access tokens are supported");
        }

        AccountType accountType = resolveAccountType(bearerToken.getToken());
        Jwt jwt = decode(accountType, bearerToken.getToken());
        AppPrincipal principal = createPrincipal(accountType, jwt);

        requireNotRevoked(principal, jwt);

        UsernamePasswordAuthenticationToken result =
                new UsernamePasswordAuthenticationToken(
                        principal,
                        null,
                        createAuthorities(principal)
                );
        result.setDetails(bearerToken.getDetails());
        return result;
    }

    private AccountType resolveAccountType(String token) {
        AccountType accountType = accountTypesByIssuer.get(parseIssuer(token));

        if (accountType == null) {
            throw new InvalidBearerTokenException("Access token issuer is not trusted");
        }

        return accountType;
    }

    private String parseIssuer(String token) {
        try {
            JWTClaimsSet claims = JWTParser.parse(token).getJWTClaimsSet();
            return claims == null ? null : claims.getIssuer();
        } catch (ParseException | IllegalArgumentException exception) {
            throw new InvalidBearerTokenException("Access token is malformed", exception);
        }
    }

    private Jwt decode(AccountType accountType, String token) {
        try {
            return jwtDecoders.get(accountType).decode(token);
        } catch (JwtValidationException exception) {
            if (isExpired(exception)) {
                throw new CredentialsExpiredException("Access token has expired", exception);
            }
            throw new InvalidBearerTokenException("Access token is invalid", exception);
        } catch (BadJwtException exception) {
            throw new InvalidBearerTokenException("Access token is invalid", exception);
        } catch (JwtException exception) {
            throw new AuthenticationServiceException("Keycloak signing keys are unavailable", exception);
        }
    }

    private boolean isExpired(JwtValidationException exception) {
        return exception.getErrors().stream()
                .anyMatch(error -> KeycloakJwtDecoderFactory.TOKEN_EXPIRED_ERROR_CODE
                        .equals(error.getErrorCode()));
    }

    private AppPrincipal createPrincipal(AccountType accountType, Jwt jwt) {
        Number accountId = jwt.getClaim(KeycloakJwtDecoderFactory.ACCOUNT_ID_CLAIM);

        return new AppPrincipal(
                accountId.longValue(),
                accountType,
                accountType == AccountType.ADMIN ? parseAdminRoles(jwt) : Set.of()
        );
    }

    private Set<String> parseAdminRoles(Jwt jwt) {
        if (!(jwt.getClaim(REALM_ACCESS_CLAIM) instanceof Map<?, ?> realmAccess)
                || !(realmAccess.get(ROLES_CLAIM) instanceof Collection<?> roles)) {
            return Set.of();
        }

        return roles.stream()
                .map(String::valueOf)
                .filter(ADMIN_ROLES::contains)
                .collect(Collectors.toUnmodifiableSet());
    }

    private void requireNotRevoked(AppPrincipal principal, Jwt jwt) {
        final boolean revoked;

        try {
            revoked = accessTokenRevocationService.isRevoked(
                    principal.accountType(),
                    principal.subjectId(),
                    jwt.getIssuedAt()
            );
        } catch (DataAccessException exception) {
            throw new AuthenticationServiceException(
                    "Access token revocation state is unavailable",
                    exception
            );
        }

        if (revoked) {
            throw new InvalidBearerTokenException("Access token has been revoked");
        }
    }

    private List<GrantedAuthority> createAuthorities(AppPrincipal principal) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority(
                principal.accountType().accountAuthority()
        ));

        principal.roles().stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .forEach(authorities::add);

        return List.copyOf(authorities);
    }
}
