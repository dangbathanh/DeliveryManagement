package com.project.order_and_delivery_management.payout.internal.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;

import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Getter
@Setter
@Validated
@Configuration
@ConditionalOnExpression(
        "'${payout.enabled:false}' == 'true'"
                + " or '${refund.enabled:false}' == 'true'"
)
@ConfigurationProperties(prefix = "payout.encryption")
public class PayoutEncryptionProperties {

    @NotBlank
    private String activeKeyId;

    @NotEmpty
    private Map<String, String> keys = new HashMap<>();

    @AssertTrue(
            message = "Payout encryption key configuration is invalid"
    )
    public boolean isKeyConfigurationValid() {
        if (!StringUtils.hasText(activeKeyId)
                || keys == null
                || keys.isEmpty()
                || !keys.containsKey(activeKeyId)) {
            return false;
        }

        return keys.entrySet().stream().allMatch(entry ->
                StringUtils.hasText(entry.getKey())
                        && isValidAesKey(entry.getValue())
        );
    }

    private boolean isValidAesKey(String base64Key) {
        if (!StringUtils.hasText(base64Key)) {
            return false;
        }

        try {
            int length = Base64.getDecoder()
                    .decode(base64Key)
                    .length;

            return length == 16
                    || length == 24
                    || length == 32;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}