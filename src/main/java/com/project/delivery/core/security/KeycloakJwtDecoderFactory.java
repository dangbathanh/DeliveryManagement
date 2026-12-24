package com.project.delivery.core.security;

import com.project.delivery.core.config.KeycloakProperties;
import com.project.delivery.core.constant.AccountType;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
public class KeycloakJwtDecoderFactory {

    static final String ACCOUNT_ID_CLAIM = "account_id";
    static final String TOKEN_EXPIRED_ERROR_CODE = "token_expired";

    private static final String JWK_SET_PATH = "/protocol/openid-connect/certs";

    private final KeycloakProperties properties;

    public JwtDecoder create(AccountType accountType) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withJwkSetUri(properties.issuer(accountType) + JWK_SET_PATH)
                .jwsAlgorithm(SignatureAlgorithm.RS256)
                .build();

        decoder.setJwtValidator(createValidator(accountType));
        return decoder;
    }

    OAuth2TokenValidator<Jwt> createValidator(AccountType accountType) {
        JwtTimestampValidator timestampValidator =
                new JwtTimestampValidator(properties.getClockSkew());
        timestampValidator.setAllowEmptyExpiryClaim(false);

        return new DelegatingOAuth2TokenValidator<>(
                List.<OAuth2TokenValidator<Jwt>>of(
                        this::validateExpiry,
                        timestampValidator,
                        new JwtIssuerValidator(properties.issuer(accountType)),
                        new JwtClaimValidator<List<String>>(
                                JwtClaimNames.AUD,
                                audience -> audience != null
                                        && audience.contains(properties.getAudience())
                        ),
                        new JwtClaimValidator<Object>(
                                ACCOUNT_ID_CLAIM,
                                KeycloakJwtDecoderFactory::isValidAccountId
                        )
                )
        );
    }

    private OAuth2TokenValidatorResult validateExpiry(Jwt jwt) {
        Instant expiresAt = jwt.getExpiresAt();

        if (expiresAt != null
                && Instant.now().minus(properties.getClockSkew()).isAfter(expiresAt)) {
            return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error(TOKEN_EXPIRED_ERROR_CODE, "Access token has expired", null)
            );
        }

        return OAuth2TokenValidatorResult.success();
    }

    private static boolean isValidAccountId(Object value) {
        return (value instanceof Long || value instanceof Integer)
                && ((Number) value).longValue() > 0;
    }
}
