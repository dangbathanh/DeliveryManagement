package com.project.order_and_delivery_management.core.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private final Cors cors = new Cors();
    private final Security security = new Security();
    private final Jwt jwt = new Jwt();
    private final Async async = new Async();

    @Getter
    @Setter
    public static class Cors {
        private List<String> allowedOriginPatterns = List.of("*");
        private List<String> allowedHeaders = List.of("*");
        private List<String> allowedMethods = List.of("*");
        private boolean allowCredentials = true;
    }

    @Getter
    @Setter
    public static class Security {
        private List<String> publicUris = new ArrayList<>();
    }

    @Getter
    @Setter
    public static class Jwt {
        private String secretKey;
        private long accessTokenExpirationMinutes = 15;
        private long refreshTokenExpirationDays = 7;
    }

    @Getter
    @Setter
    public static class Async {
        private int corePoolSize = 1;
        private int maxPoolSize = 10;
        private int queueCapacity = 500;
        private String threadNamePrefix = "TaskExecutor-";
    }
}
