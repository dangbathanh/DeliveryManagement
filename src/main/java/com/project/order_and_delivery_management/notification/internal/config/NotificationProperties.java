package com.project.order_and_delivery_management.notification.internal.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "notification")
public class NotificationProperties {

    private final Firebase firebase = new Firebase();
    private final Async async = new Async();

    @Getter
    @Setter
    public static class Firebase {
        private boolean enabled;
        private String projectId;
    }

    @Getter
    @Setter
    public static class Async {
        private int corePoolSize = 1;
        private int maxPoolSize = 4;
        private int queueCapacity = 200;
        private String threadNamePrefix =
                "NotificationExecutor-";
    }
}