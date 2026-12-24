package com.project.delivery.order.internal.service;

import com.project.delivery.core.constant.KafkaTopics;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.order.api.event.OrderOpenedForAssignmentEvent;
import com.project.delivery.order.internal.entity.Order;
import com.project.delivery.outbox.api.service.OutboxEventWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class OrderOutboxPublisher {

    private final OutboxEventWriter outboxEventWriter;

    public void publishOpenedForAssignment(Order order, Instant occurredAt) {
        // Kiểm tra: chỉ đơn CREATED mới được tìm Shipper
        if (order.getStatus() != OrderStatus.CREATED) {
            throw new IllegalStateException("Order is not open for assignment in status " + order.getStatus());
        }

        // [outbox] Ghi event vào bảng outbox, Debezium sẽ đưa lên Kafka
        outboxEventWriter.append(
                KafkaTopics.ORDER_EVENTS,
                order.getId().toString(),
                OrderOpenedForAssignmentEvent.EVENT_TYPE,
                new OrderOpenedForAssignmentEvent(order.getId(), occurredAt)
        );
    }
}
