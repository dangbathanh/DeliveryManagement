package com.project.order_and_delivery_management.payment.internal.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Getter
@Setter
@Validated
@Configuration
@ConfigurationProperties(prefix = "payment.payos")
public class PayosPaymentProperties {

    @NotBlank
    private String baseUrl;

    @NotBlank
    private String checkoutBaseUrl;

    @NotBlank
    private String clientId;

    @NotBlank
    private String apiKey;

    @NotBlank
    private String checksumKey;

    @NotBlank
    private String returnUrl;

    @NotBlank
    private String cancelUrl;

    @NotNull
    private Duration connectTimeout;

    @NotNull
    private Duration readTimeout;

    @NotNull
    private Duration checkoutTtl;

    @Positive
    private Long createMinAmountVnd;

    @Positive
    private Long createMaxAmountVnd;

    @AssertTrue(message = "payOS durations must be positive")
    public boolean isDurationConfigurationValid() {
        return isPositive(connectTimeout)
                && isPositive(readTimeout)
                && isPositive(checkoutTtl);
    }

    private boolean isPositive(Duration duration) {
        return duration != null
                && !duration.isZero()
                && !duration.isNegative();
    }

    @AssertTrue(message = "payOS create amount range is invalid")
    public boolean isCreateAmountConfigurationValid() {
        return createMinAmountVnd != null
                && createMaxAmountVnd != null
                && createMinAmountVnd <= createMaxAmountVnd;
    }

}