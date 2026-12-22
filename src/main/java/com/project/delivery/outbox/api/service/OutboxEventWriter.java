package com.project.delivery.outbox.api.service;

public interface OutboxEventWriter {

    void append(String topic, String messageKey, String eventType, Object payload);
}
