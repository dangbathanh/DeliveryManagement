package com.project.delivery.assignment.internal.service;

import com.project.delivery.core.constant.KafkaEventHeaders;
import com.project.delivery.core.constant.KafkaTopics;
import com.project.delivery.order.api.event.OrderOpenedForAssignmentEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventConsumer {

    private static final String GROUP_ID = "delivery-assignment";

    private final OrderMatchingInitializationService initializationService;
    private final OrderMatchingService matchingService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = KafkaTopics.ORDER_EVENTS, groupId = GROUP_ID)
    public void consume(ConsumerRecord<String, String> record) {
        // Đọc loại event từ header Kafka
        String eventType = readEventType(record);

        if (eventType == null) {
            log.warn(
                    "Order event without type ignored topic={} partition={} offset={}",
                    record.topic(),
                    record.partition(),
                    record.offset()
            );
            return;
        }

        if (OrderOpenedForAssignmentEvent.EVENT_TYPE.equals(eventType)) {
            // Đơn vừa sẵn sàng: tạo Matching rồi tìm Shipper
            handleOpenedForAssignment(record.value());
        }
    }

    private void handleOpenedForAssignment(String payload) {
        // Lấy orderId từ JSON của event
        Long orderId = objectMapper.readValue(payload, OrderOpenedForAssignmentEvent.class).orderId();

        // Tạo Matching nếu chưa có; đơn không còn CREATED thì dừng
        if (initializationService.ensureMatching(orderId)) {
            searchShipper(orderId);
        }
    }

    private void searchShipper(Long orderId) {
        try {
            // Tìm Shipper gần nhất và gửi Offer; lỗi thì scheduler tìm lại
            matchingService.process(orderId);
        } catch (RuntimeException exception) {
            log.error(
                    "Order matching processing failed, scheduler will retry orderId={}",
                    orderId,
                    exception
            );
        }
    }

    private String readEventType(ConsumerRecord<String, String> record) {
        Header header = record.headers().lastHeader(KafkaEventHeaders.EVENT_TYPE);
        return header == null ? null : new String(header.value(), StandardCharsets.UTF_8);
    }
}
