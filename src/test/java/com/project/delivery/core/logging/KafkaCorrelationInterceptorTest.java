package com.project.delivery.core.logging;

import com.project.delivery.core.constant.KafkaEventHeaders;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;

class KafkaCorrelationInterceptorTest {

    private static final String EVENT_ID = "0f8fad5b-d9cb-469f-a165-70867728950e";

    @SuppressWarnings("unchecked")
    private final Consumer<Object, Object> consumer = mock(Consumer.class);
    private final KafkaCorrelationInterceptor interceptor = new KafkaCorrelationInterceptor();

    @AfterEach
    void clearCorrelationId() {
        CorrelationId.clear();
    }

    @Test
    void intercept_usesCorrelationIdHeader() {
        ConsumerRecord<Object, Object> message = message();
        addHeader(message, KafkaEventHeaders.CORRELATION_ID, "request-123");
        addHeader(message, KafkaEventHeaders.EVENT_ID, EVENT_ID);

        assertSame(message, interceptor.intercept(message, consumer));
        assertEquals("request-123", MDC.get(CorrelationId.MDC_KEY));
    }

    @Test
    void intercept_withoutCorrelationIdHeader_usesEventId() {
        ConsumerRecord<Object, Object> message = message();
        addHeader(message, KafkaEventHeaders.EVENT_ID, EVENT_ID);

        interceptor.intercept(message, consumer);

        assertEquals(EVENT_ID, MDC.get(CorrelationId.MDC_KEY));
    }

    @Test
    void intercept_withInvalidCorrelationIdHeader_usesEventId() {
        ConsumerRecord<Object, Object> message = message();
        addHeader(message, KafkaEventHeaders.CORRELATION_ID, "forged\nvalue");
        addHeader(message, KafkaEventHeaders.EVENT_ID, EVENT_ID);

        interceptor.intercept(message, consumer);

        assertEquals(EVENT_ID, MDC.get(CorrelationId.MDC_KEY));
    }

    @Test
    void intercept_withoutHeaders_usesRecordPosition() {
        interceptor.intercept(message(), consumer);

        assertEquals("order-events-2-15", MDC.get(CorrelationId.MDC_KEY));
    }

    @Test
    void afterRecord_clearsCorrelationId() {
        ConsumerRecord<Object, Object> message = message();
        interceptor.intercept(message, consumer);

        interceptor.afterRecord(message, consumer);

        assertNull(MDC.get(CorrelationId.MDC_KEY));
    }

    @Test
    void clearThreadState_clearsCorrelationId() {
        interceptor.intercept(message(), consumer);

        interceptor.clearThreadState(consumer);

        assertNull(MDC.get(CorrelationId.MDC_KEY));
    }

    @Test
    void listenerContainers_useInterceptor() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(KafkaAutoConfiguration.class))
                .withBean(KafkaCorrelationInterceptor.class)
                .run(context -> assertSame(
                        context.getBean(KafkaCorrelationInterceptor.class),
                        context.getBean(ConcurrentKafkaListenerContainerFactory.class)
                                .createContainer("order-events")
                                .getRecordInterceptor()
                ));
    }

    private ConsumerRecord<Object, Object> message() {
        return new ConsumerRecord<>("order-events", 2, 15L, "42", "{}");
    }

    private void addHeader(ConsumerRecord<Object, Object> message, String name, String value) {
        message.headers().add(name, value.getBytes(StandardCharsets.UTF_8));
    }
}
