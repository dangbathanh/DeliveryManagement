package com.project.delivery.core.config;

import com.project.delivery.core.constant.KafkaTopics;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class KafkaTopicConfig {

    private final KafkaTopicProperties properties;

    @Bean
    public NewTopic orderEventsTopic() {
        return createTopic(KafkaTopics.ORDER_EVENTS);
    }

    @Bean
    public NewTopic orderEventsDeadLetterTopic() {
        return createTopic(KafkaTopics.ORDER_EVENTS_DLT);
    }

    private NewTopic createTopic(String name) {
        return new NewTopic(
                name,
                properties.getPartitions(),
                properties.getReplicas()
        );
    }
}