package com.project.delivery.core.logging;

import com.project.delivery.core.constant.KafkaEventHeaders;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.springframework.kafka.listener.RecordInterceptor;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
public class KafkaCorrelationInterceptor implements RecordInterceptor<Object, Object> {

    @Override
    public ConsumerRecord<Object, Object> intercept(
            ConsumerRecord<Object, Object> record,
            Consumer<Object, Object> consumer
    ) {
        CorrelationId.set(resolveCorrelationId(record));
        return record;
    }

    @Override
    public void afterRecord(ConsumerRecord<Object, Object> record, Consumer<Object, Object> consumer) {
        CorrelationId.clear();
    }

    @Override
    public void clearThreadState(Consumer<?, ?> consumer) {
        CorrelationId.clear();
    }

    private String resolveCorrelationId(ConsumerRecord<Object, Object> record) {
        String correlationId = readHeader(record, KafkaEventHeaders.CORRELATION_ID);

        if (CorrelationId.isValid(correlationId)) {
            return correlationId;
        }

        String eventId = readHeader(record, KafkaEventHeaders.EVENT_ID);

        if (CorrelationId.isValid(eventId)) {
            return eventId;
        }

        return record.topic() + "-" + record.partition() + "-" + record.offset();
    }

    private String readHeader(ConsumerRecord<Object, Object> record, String name) {
        Header header = record.headers().lastHeader(name);

        if (header == null || header.value() == null) {
            return null;
        }

        return new String(header.value(), StandardCharsets.UTF_8);
    }
}
