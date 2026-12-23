package com.project.delivery.core.config;

import com.project.delivery.core.constant.AccountType;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;

@Getter
@Setter
@Validated
@Configuration
@ConfigurationProperties(prefix = "app.keycloak")
public class KeycloakProperties {

    @NotBlank
    @Pattern(regexp = "https?://.*[^/]")
    private String baseUrl;

    @NotBlank
    private String audience;

    @NotNull
    private Duration clockSkew;

    @NotNull
    private Duration accessTokenLifespan;

    @NotNull
    private Map<AccountType, String> realms = new EnumMap<>(AccountType.class);

    public String realm(AccountType accountType) {
        return realms.get(accountType);
    }

    public String issuer(AccountType accountType) {
        return baseUrl + "/realms/" + realm(accountType);
    }

    @AssertTrue(message = "Every account type needs its own Keycloak realm")
    public boolean isRealmConfigurationValid() {
        return realms != null
                && realms.size() == AccountType.values().length
                && realms.values().stream().allMatch(StringUtils::hasText)
                && realms.values().stream().distinct().count() == realms.size();
    }

    @AssertTrue(message = "Keycloak token durations are invalid")
    public boolean isTokenConfigurationValid() {
        return clockSkew != null
                && !clockSkew.isNegative()
                && accessTokenLifespan != null
                && accessTokenLifespan.isPositive();
    }
}
