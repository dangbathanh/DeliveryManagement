package com.project.delivery.auth.internal.config;

import com.project.delivery.core.config.KeycloakProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

@Configuration
@RequiredArgsConstructor
public class KeycloakRestClientConfig {

    private final KeycloakProperties keycloakProperties;
    private final KeycloakBackendClientProperties backendClientProperties;

    @Bean("keycloakRestClient")
    public RestClient keycloakRestClient() {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(backendClientProperties.getConnectTimeout())
                .build();

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(backendClientProperties.getReadTimeout());

        return RestClient.builder()
                .requestFactory(requestFactory)
                .baseUrl(keycloakProperties.getBaseUrl())
                .build();
    }
}
