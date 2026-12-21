package com.project.delivery.core.config;

import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@Configuration
@ConfigurationProperties(prefix = "messaging.kafka")
public class KafkaTopicProperties {

    @Min(1)
    private int partitions;

    @Min(1)
    private short replicas;
}