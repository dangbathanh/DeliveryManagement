package com.project.order_and_delivery_management.payout.internal.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

@Configuration
@RequiredArgsConstructor
@ConditionalOnExpression(
        "'${payout.enabled:false}' == 'true'"
                + " or ("
                + "'${refund.enabled:false}' == 'true'"
                + " and "
                + "'${refund.provider:MOCK}'"
                + " == 'PAYOS_PAYOUT'"
                + ")"
)
public class PayosPayoutRestClientConfig {

    private final PayosPayoutProperties properties;

    @Bean("payosPayoutRestClient")
    public RestClient payosPayoutRestClient() {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.getConnectTimeout())
                .build();

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);

        requestFactory.setReadTimeout(
                properties.getReadTimeout()
        );

        return RestClient.builder()
                .requestFactory(requestFactory)
                .baseUrl(properties.getBaseUrl())
                .defaultHeader(
                        "x-client-id",
                        properties.getClientId()
                )
                .defaultHeader(
                        "x-api-key",
                        properties.getApiKey()
                )
                .build();
    }
}