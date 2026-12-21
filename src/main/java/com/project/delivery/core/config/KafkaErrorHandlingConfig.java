package com.project.delivery.core.config;

import com.project.delivery.core.constant.KafkaTopics;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.ExponentialBackOff;
import tools.jackson.core.JacksonException;

@Configuration
public class KafkaErrorHandlingConfig {

    private static final long INITIAL_INTERVAL_MILLIS = 1_000L;
    private static final double INTERVAL_MULTIPLIER = 2.0;
    private static final long MAX_RETRIES = 4L;

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaOperations<?, ?> kafkaOperations) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                kafkaOperations,
                (record, exception) -> new TopicPartition(record.topic() + KafkaTopics.DLT_SUFFIX, record.partition())
        );

        ExponentialBackOff backOff = new ExponentialBackOff(INITIAL_INTERVAL_MILLIS, INTERVAL_MULTIPLIER);
        backOff.setMaxAttempts(MAX_RETRIES);

        DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, backOff);
        errorHandler.addNotRetryableExceptions(JacksonException.class, IllegalArgumentException.class);
        return errorHandler;
    }
}
