package com.project.delivery.core.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.data.redis.autoconfigure.RedisMessageListenerContainerConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Slf4j
@Configuration
public class RedisListenerConfig {

    private static final int QUEUE_CAPACITY = 1_000;

    @Bean(autowireCandidate = false)
    public ThreadPoolTaskExecutor redisListenerTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(1);
        executor.setQueueCapacity(QUEUE_CAPACITY);
        executor.setThreadNamePrefix("RedisListener-");
        executor.setRejectedExecutionHandler((task, pool) ->
                log.warn("Redis Pub/Sub message dropped. queueSize={}", pool.getQueue().size()));
        return executor;
    }

    @Bean
    public RedisMessageListenerContainer redisMessageListenerContainer(
            RedisMessageListenerContainerConfigurer configurer,
            RedisConnectionFactory connectionFactory
    ) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        configurer.configure(container, connectionFactory);
        container.setTaskExecutor(redisListenerTaskExecutor());
        return container;
    }
}
