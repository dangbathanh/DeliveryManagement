package com.project.delivery.outbox.internal.service.impl;

import com.project.delivery.core.constant.KafkaTopics;
import com.project.delivery.core.logging.CorrelationId;
import com.project.delivery.outbox.api.service.OutboxEventWriter;
import com.project.delivery.outbox.internal.entity.OutboxEvent;
import com.project.delivery.outbox.internal.repository.OutboxEventRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Bean;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mariadb.MariaDBContainer;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Testcontainers
@DataJpaTest
@ActiveProfiles("test")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ImportAutoConfiguration(JacksonAutoConfiguration.class)
@Import({OutboxEventWriterImpl.class, OutboxEventWriterIntegrationTest.TestConfig.class})
class OutboxEventWriterIntegrationTest {

    private static final String EVENT_TYPE = "TestEvent";

    @Container
    @ServiceConnection
    static final MariaDBContainer MARIA_DB = new MariaDBContainer("mariadb:11.8");

    @Autowired
    private OutboxEventWriter writer;

    @Autowired
    private OutboxEventRepository repository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @BeforeEach
    void cleanUp() {
        repository.deleteAllInBatch();
    }

    @AfterEach
    void clearCorrelationId() {
        CorrelationId.clear();
    }

    @Test
    void append_withoutTransaction_isRejected() {
        assertThrows(
                IllegalTransactionStateException.class,
                () -> writer.append(KafkaTopics.ORDER_EVENTS, "1", EVENT_TYPE, Map.of("orderId", 1))
        );
    }

    @Test
    void append_whenTransactionRollsBack_leavesNoEvent() {
        transactionTemplate.executeWithoutResult(status -> {
            writer.append(KafkaTopics.ORDER_EVENTS, "1", EVENT_TYPE, Map.of("orderId", 1));
            repository.flush();
            status.setRollbackOnly();
        });

        assertEquals(0, repository.count());
    }

    @Test
    void append_insideTransaction_storesRoutingColumnsAndJsonPayload() {
        transactionTemplate.executeWithoutResult(status -> {
            writer.append(KafkaTopics.ORDER_EVENTS, "7", EVENT_TYPE, Map.of("orderId", 7));
            writer.append(KafkaTopics.ORDER_EVENTS, "7", EVENT_TYPE, Map.of("orderId", 7));
        });

        List<OutboxEvent> events = repository.findAll();
        assertEquals(2, events.size());

        OutboxEvent event = events.getFirst();
        assertEquals(KafkaTopics.ORDER_EVENTS, event.getTopic());
        assertEquals("7", event.getMessageKey());
        assertEquals(EVENT_TYPE, event.getEventType());
        assertEquals("{\"orderId\":7}", event.getPayload());
        assertNotEquals(events.get(0).getEventId(), events.get(1).getEventId());
    }

    @Test
    void append_storesCorrelationIdOfCurrentThread() {
        CorrelationId.set("request-123");

        transactionTemplate.executeWithoutResult(status ->
                writer.append(KafkaTopics.ORDER_EVENTS, "7", EVENT_TYPE, Map.of("orderId", 7))
        );

        assertEquals("request-123", repository.findAll().getFirst().getCorrelationId());
    }

    @Test
    void append_withoutCorrelationId_storesNull() {
        transactionTemplate.executeWithoutResult(status ->
                writer.append(KafkaTopics.ORDER_EVENTS, "7", EVENT_TYPE, Map.of("orderId", 7))
        );

        assertNull(repository.findAll().getFirst().getCorrelationId());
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
