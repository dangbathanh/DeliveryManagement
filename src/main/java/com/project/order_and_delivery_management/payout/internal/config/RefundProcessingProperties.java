package com.project.order_and_delivery_management.payout.internal.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Getter
@Setter
@Validated
@Configuration
@ConfigurationProperties(prefix = "refund.processing")
@ConditionalOnProperty(
        prefix = "refund",
        name = "enabled",
        havingValue = "true"
)
public class RefundProcessingProperties {

    private boolean enabled;

    @Min(1)
    private int batchSize;

    @NotNull
    private Duration fixedDelay;

    @NotNull
    private Duration initialDelay;

    @AssertTrue(
            message = "Refund processing durations are invalid"
    )
    public boolean isSchedulingConfigurationValid() {
        return fixedDelay != null
                && !fixedDelay.isZero()
                && !fixedDelay.isNegative()
                && initialDelay != null
                && !initialDelay.isNegative();
    }
}