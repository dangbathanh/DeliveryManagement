package com.project.order_and_delivery_management.payout.internal.config;

import com.project.order_and_delivery_management.payout.internal.model.MockRefundLookupOutcome;
import com.project.order_and_delivery_management.payout.internal.model.MockRefundOutcome;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@Configuration
@ConditionalOnExpression(
        "'${refund.enabled:false}' == 'true'"
                + " and '${refund.provider:MOCK}' == 'MOCK'"
)
@ConfigurationProperties(prefix = "refund.mock")
public class MockRefundProperties {

    @NotNull
    private MockRefundOutcome outcome =
            MockRefundOutcome.SUCCEEDED;

    @NotNull
    private MockRefundLookupOutcome lookupOutcome =
            MockRefundLookupOutcome.SUCCEEDED;

}