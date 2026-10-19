package com.project.order_and_delivery_management.payout.internal.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@Configuration
@ConditionalOnProperty(
        prefix = "payout",
        name = "enabled",
        havingValue = "true"
)
@ConfigurationProperties(prefix = "payout.withdrawal")
public class WithdrawalProperties {

    @Positive
    private Long minAmountVnd;

    @Positive
    private Long maxAmountVnd;

    @Positive
    private Long maxDailyAmountVnd;

    @Positive
    private Integer maxDailyCount;

    @AssertTrue(message = "Withdrawal amount limits are invalid")
    public boolean isAmountConfigurationValid() {
        return minAmountVnd != null
                && maxAmountVnd != null
                && maxDailyAmountVnd != null
                && minAmountVnd <= maxAmountVnd
                && maxAmountVnd <= maxDailyAmountVnd;
    }
}