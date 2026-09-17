package com.project.order_and_delivery_management.assignment.internal.config;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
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
@ConfigurationProperties(prefix = "assignment.matching")
public class AssignmentMatchingProperties {

    private boolean enabled;

    @Min(1)
    @Max(BaseConstant.ASSIGNMENT_MAX_PAGE_SIZE)
    private int batchSize;

    @DecimalMin("0.001")
    @DecimalMax("20.0")
    private double radiusKilometers;

    @Min(1)
    @Max(BaseConstant.SHIPPER_LOCATION_MAX_RESULT)
    private int candidateLimit;

    @NotNull
    private Duration searchWindow;

    @NotNull
    private Duration retryDelay;

    @NotNull
    private Duration fixedDelay;

    @NotNull
    private Duration initialDelay;

    @AssertTrue(message = "Assignment matching durations are invalid")
    public boolean isDurationConfigurationValid() {
        return isPositive(searchWindow)
                && isPositive(retryDelay)
                && isPositive(fixedDelay)
                && initialDelay != null
                && !initialDelay.isNegative()
                && searchWindow.compareTo(
                BaseConstant.DELIVERY_OFFER_TTL
        ) > 0;
    }

    private boolean isPositive(Duration duration) {
        return duration != null
                && !duration.isZero()
                && !duration.isNegative();
    }
}