package com.project.delivery.core.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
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
@ConfigurationProperties(prefix = "app.account-access")
public class AccountAccessProperties {

    @Valid
    @NotNull
    private Job identitySync = new Job();

    @Valid
    @NotNull
    private Job suspensionExpiry = new Job();

    @Getter
    @Setter
    public static class Job {

        private boolean enabled;

        @Min(1)
        private int batchSize;

        @NotNull
        private Duration fixedDelay;

        @NotNull
        private Duration initialDelay;

        @AssertTrue(message = "Account access job durations are invalid")
        public boolean isSchedulingConfigurationValid() {
            return fixedDelay != null
                    && fixedDelay.isPositive()
                    && initialDelay != null
                    && !initialDelay.isNegative();
        }
    }
}
