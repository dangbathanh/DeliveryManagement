package com.project.order_and_delivery_management.core.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.serializer.SerializationException;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
final class RedisJsonCodec {

    private final ObjectMapper objectMapper;

    String serialize(Object value) {
        if (value == null) {
            throw new IllegalArgumentException(
                    "Redis value must not be null"
            );
        }

        try {
            return objectMapper.writeValueAsString(value);
        } catch (JacksonException exception) {
            throw new SerializationException(
                    "Failed to serialize Redis value type="
                            + value.getClass().getName(),
                    exception
            );
        }
    }

    <T> T deserialize(String jsonValue, Class<T> type) {
        if (jsonValue == null) {
            throw new IllegalArgumentException(
                    "Redis JSON value must not be null"
            );
        }

        if (type == null) {
            throw new IllegalArgumentException(
                    "Redis target type must not be null"
            );
        }

        try {
            T value = objectMapper.readValue(jsonValue, type);

            if (value == null) {
                throw new SerializationException(
                        "Redis JSON must not deserialize to null"
                );
            }

            return value;
        } catch (JacksonException exception) {
            throw new SerializationException(
                    "Failed to deserialize Redis value targetType="
                            + type.getName(),
                    exception
            );
        }
    }
}