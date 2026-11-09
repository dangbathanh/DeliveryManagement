package com.project.delivery.payout.internal.config;

import com.project.delivery.core.constant.RefundProvider;
import jakarta.validation.constraints.NotNull;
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
        prefix = "refund",
        name = "enabled",
        havingValue = "true"
)
@ConfigurationProperties(prefix = "refund")
public class RefundProperties {

    @NotNull
    private RefundProvider provider;
}