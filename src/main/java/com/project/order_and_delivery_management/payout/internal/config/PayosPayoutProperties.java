package com.project.order_and_delivery_management.payout.internal.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Getter
@Setter
@Validated
@Configuration
@ConditionalOnExpression(
        "'${payout.enabled:false}' == 'true'"
                + " or ("
                + "'${refund.enabled:false}' == 'true'"
                + " and "
                + "'${refund.provider:MOCK}'"
                + " == 'PAYOS_PAYOUT'"
                + ")"
)
@ConfigurationProperties(prefix = "payout.payos")
public class PayosPayoutProperties {

    @NotBlank
    private String baseUrl;

    @NotBlank
    private String clientId;

    @NotBlank
    private String apiKey;

    @NotBlank
    private String checksumKey;

    @NotNull
    private Duration connectTimeout;

    @NotNull
    private Duration readTimeout;

    @AssertTrue(message = "payOS payout timeouts must be positive")
    public boolean isTimeoutConfigurationValid() {
        return isPositive(connectTimeout)
                && isPositive(readTimeout);
    }

    private boolean isPositive(Duration duration) {
        return duration != null
                && !duration.isZero()
                && !duration.isNegative();
    }
}