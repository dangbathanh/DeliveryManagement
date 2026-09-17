package com.project.order_and_delivery_management.notification.internal.config;

import com.project.order_and_delivery_management.core.config.MdcTaskDecorator;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration
@RequiredArgsConstructor
public class NotificationAsyncConfig {

    private final NotificationProperties notificationProperties;

    @Bean("notificationTaskExecutor")
    public Executor notificationTaskExecutor() {
        NotificationProperties.Async properties =
                notificationProperties.getAsync();

        ThreadPoolTaskExecutor executor =
                new ThreadPoolTaskExecutor();

        executor.setCorePoolSize(properties.getCorePoolSize());
        executor.setMaxPoolSize(properties.getMaxPoolSize());
        executor.setQueueCapacity(properties.getQueueCapacity());
        executor.setThreadNamePrefix(
                properties.getThreadNamePrefix()
        );
        executor.setTaskDecorator(new MdcTaskDecorator());
        executor.initialize();

        return executor;
    }
}