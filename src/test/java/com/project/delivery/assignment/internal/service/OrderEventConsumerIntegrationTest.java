package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.internal.config.AssignmentMatchingProperties;
import com.project.delivery.assignment.internal.entity.OrderMatching;
import com.project.delivery.assignment.internal.model.MatchingResult;
import com.project.delivery.assignment.internal.repository.OrderMatchingRepository;
import com.project.delivery.core.config.KafkaErrorHandlingConfig;
import com.project.delivery.core.config.KafkaTopicConfig;
import com.project.delivery.core.config.KafkaTopicProperties;
import com.project.delivery.core.constant.KafkaEventHeaders;
import com.project.delivery.core.constant.KafkaTopics;
import com.project.delivery.core.constant.OrderMatchingStatus;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.delivery.order.api.event.OrderOpenedForAssignmentEvent;
import com.project.delivery.order.api.service.OrderAssignmentService;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.mariadb.MariaDBContainer;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Testcontainers
@DataJpaTest(properties = {
        "spring.datasource.hikari.connection-init-sql=SET FOREIGN_KEY_CHECKS=0",
        "spring.kafka.admin.auto-create=true",
        "spring.kafka.listener.auto-startup=true"
})
@ActiveProfiles("test")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ImportAutoConfiguration({JacksonAutoConfiguration.class, KafkaAutoConfiguration.class})
@Import({
        AssignmentMatchingProperties.class,
        KafkaTopicProperties.class,
        KafkaTopicConfig.class,
        KafkaErrorHandlingConfig.class,
        OrderEventConsumer.class,
        OrderMatchingInitializationService.class,
        OrderEventConsumerIntegrationTest.TestConfig.class
})
class OrderEventConsumerIntegrationTest {

    private static final int WAIT_MILLIS = 20_000;
    private static final AtomicLong ORDER_IDS = new AtomicLong(1_000);

    @Container
    @ServiceConnection
    static final MariaDBContainer MARIA_DB = new MariaDBContainer("mariadb:11.8");

    @Container
    @ServiceConnection
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.2.1");

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private ConsumerFactory<String, String> consumerFactory;

    @Autowired
    private OrderMatchingRepository matchingRepository;

    @MockitoBean
    private OrderAssignmentService orderService;

    @MockitoBean
    private OrderMatchingService matchingService;

    private long orderId;

    @BeforeEach
    void setUp() {
        orderId = ORDER_IDS.incrementAndGet();
    }

    @Test
    void consume_deliveredTwice_createsOneMatchingAndProcessesIt() {
        AssignmentOrderStateSnapshot order = orderIn(OrderStatus.CREATED);
        when(orderService.lockForAssignmentProcessing(orderId)).thenReturn(order);

        sendOpened(orderId);
        sendOpened(orderId);

        verify(matchingService, timeout(WAIT_MILLIS).times(2)).process(anyLong(), anyLong());
        OrderMatching matching = matchingRepository.findByOrderId(orderId).orElseThrow();
        verify(matchingService, times(2)).process(matching.getId(), orderId);
        assertEquals(OrderMatchingStatus.OFFERING, matching.getStatus());
        assertNotNull(matching.getNextAttemptAt());
        assertEquals(1, matchingRepository.findByOrderIdIn(List.of(orderId)).size());
    }

    @Test
    void consume_whenOrderAlreadyCancelled_createsNoMatchingAndDoesNotSearch() {
        long nextOrderId = ORDER_IDS.incrementAndGet();
        AssignmentOrderStateSnapshot cancelledOrder = orderIn(OrderStatus.CANCELLED);
        AssignmentOrderStateSnapshot nextOrder = orderIn(OrderStatus.CREATED);
        when(orderService.lockForAssignmentProcessing(orderId)).thenReturn(cancelledOrder);
        when(orderService.lockForAssignmentProcessing(nextOrderId)).thenReturn(nextOrder);

        sendOpened(orderId);
        send(String.valueOf(orderId), OrderOpenedForAssignmentEvent.EVENT_TYPE, payload(nextOrderId));

        verify(matchingService, timeout(WAIT_MILLIS)).process(anyLong(), anyLong());
        verify(matchingService).process(matchingIdOf(nextOrderId), nextOrderId);
        assertTrue(matchingRepository.findByOrderId(orderId).isEmpty());
    }

    @Test
    void consume_whenLockFailsOnce_retriesAndCreatesMatching() {
        AssignmentOrderStateSnapshot order = orderIn(OrderStatus.CREATED);
        when(orderService.lockForAssignmentProcessing(orderId))
                .thenThrow(new IllegalStateException("temporary"))
                .thenReturn(order);

        sendOpened(orderId);

        verify(matchingService, timeout(WAIT_MILLIS)).process(anyLong(), anyLong());
        verify(matchingService).process(matchingIdOf(orderId), orderId);
    }

    @Test
    void consume_whenSearchFails_keepsMatchingAndDoesNotRetryEvent() {
        long nextOrderId = ORDER_IDS.incrementAndGet();
        AssignmentOrderStateSnapshot order = orderIn(OrderStatus.CREATED);
        when(orderService.lockForAssignmentProcessing(anyLong())).thenReturn(order);
        when(matchingService.process(anyLong(), anyLong()))
                .thenThrow(new IllegalStateException("redis down"))
                .thenReturn(MatchingResult.WAITING);

        send(String.valueOf(orderId), OrderOpenedForAssignmentEvent.EVENT_TYPE, payload(orderId));
        send(String.valueOf(orderId), OrderOpenedForAssignmentEvent.EVENT_TYPE, payload(nextOrderId));

        verify(matchingService, timeout(WAIT_MILLIS).times(2)).process(anyLong(), anyLong());
        verify(matchingService).process(matchingIdOf(orderId), orderId);
        verify(matchingService).process(matchingIdOf(nextOrderId), nextOrderId);
    }

    @Test
    void consume_withInvalidPayload_movesMessageToDeadLetterTopic() {
        String key = UUID.randomUUID().toString();

        send(key, OrderOpenedForAssignmentEvent.EVENT_TYPE, "not-json");

        ConsumerRecord<String, String> deadLetter = awaitDeadLetter(key);
        assertEquals("not-json", deadLetter.value());
        assertEquals(
                OrderOpenedForAssignmentEvent.EVENT_TYPE,
                new String(deadLetter.headers().lastHeader(KafkaEventHeaders.EVENT_TYPE).value(), StandardCharsets.UTF_8)
        );
    }

    @Test
    void consume_withMissingOrUnknownType_ignoresMessage() {
        long nextOrderId = ORDER_IDS.incrementAndGet();
        AssignmentOrderStateSnapshot order = orderIn(OrderStatus.CREATED);
        when(orderService.lockForAssignmentProcessing(anyLong())).thenReturn(order);
        String key = String.valueOf(orderId);

        send(key, null, "created");
        send(key, "SomethingElse", payload(orderId));
        send(key, OrderOpenedForAssignmentEvent.EVENT_TYPE, payload(nextOrderId));

        verify(matchingService, timeout(WAIT_MILLIS)).process(anyLong(), anyLong());
        verify(matchingService).process(matchingIdOf(nextOrderId), nextOrderId);
        assertTrue(matchingRepository.findByOrderId(orderId).isEmpty());
    }

    private static AssignmentOrderStateSnapshot orderIn(OrderStatus status) {
        AssignmentOrderStateSnapshot order = mock();
        when(order.status()).thenReturn(status);
        return order;
    }

    private Long matchingIdOf(long id) {
        return matchingRepository.findByOrderId(id).orElseThrow().getId();
    }

    private void sendOpened(long id) {
        send(String.valueOf(id), OrderOpenedForAssignmentEvent.EVENT_TYPE, payload(id));
    }

    private void send(String key, String eventType, String payload) {
        ProducerRecord<String, String> record = new ProducerRecord<>(KafkaTopics.ORDER_EVENTS, key, payload);
        if (eventType != null) {
            record.headers().add(KafkaEventHeaders.EVENT_TYPE, eventType.getBytes(StandardCharsets.UTF_8));
        }
        kafkaTemplate.send(record).join();
    }

    private static String payload(long id) {
        return "{\"orderId\":" + id + ",\"occurredAt\":\"2026-12-18T00:00:00Z\"}";
    }

    private ConsumerRecord<String, String> awaitDeadLetter(String key) {
        Instant deadline = Instant.now().plusMillis(WAIT_MILLIS);

        try (Consumer<String, String> consumer = consumerFactory.createConsumer(UUID.randomUUID().toString(), "test")) {
            consumer.subscribe(List.of(KafkaTopics.ORDER_EVENTS_DLT));
            while (Instant.now().isBefore(deadline)) {
                for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(500))) {
                    if (key.equals(record.key())) {
                        return record;
                    }
                }
            }
        }

        throw new AssertionError("No dead letter for key " + key);
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableJpaAuditing(auditorAwareRef = "testAuditor")
    static class TestConfig {

        @Bean
        AuditorAware<String> testAuditor() {
            return () -> Optional.of("SYSTEM");
        }
    }
}
