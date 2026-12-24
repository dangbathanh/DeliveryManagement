package com.project.delivery.outbox.internal.service.impl;

import com.project.delivery.core.logging.CorrelationId;
import com.project.delivery.outbox.api.service.OutboxEventWriter;
import com.project.delivery.outbox.internal.entity.OutboxEvent;
import com.project.delivery.outbox.internal.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class OutboxEventWriterImpl implements OutboxEventWriter {

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void append(String topic, String messageKey, String eventType, Object payload) {
        if (payload == null) {
            throw new IllegalArgumentException("Outbox payload must not be null");
        }

        // Đổi event thành JSON
        String json = objectMapper.writeValueAsString(payload);
        // Lưu một dòng outbox trong transaction của nơi gọi
        outboxEventRepository.save(
                OutboxEvent.create(topic, messageKey, eventType, json, CorrelationId.current())
        );
    }
}
