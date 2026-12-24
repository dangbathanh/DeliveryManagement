package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.internal.config.AssignmentMatchingProperties;
import com.project.delivery.assignment.internal.repository.OrderMatchingDueCandidateProjection;
import com.project.delivery.assignment.internal.repository.OrderMatchingRepository;
import com.project.delivery.core.constant.OrderMatchingStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "assignment.matching", name = "enabled", havingValue = "true")
public class OrderMatchingScheduler {

    private final OrderMatchingRepository matchingRepository;
    private final OrderMatchingService matchingService;
    private final AssignmentMatchingProperties properties;

    private Instant cursorNextAttemptAt = Instant.EPOCH;
    private Long cursorMatchingId = 0L;

    @Scheduled(
            fixedDelayString = "${assignment.matching.fixed-delay}",
            initialDelayString = "${assignment.matching.initial-delay}"
    )
    public synchronized void processDueMatchings() {
        // Lấy một trang Matching đã tới giờ tìm
        List<OrderMatchingDueCandidateProjection> candidates = matchingRepository.findDueCandidatesAfter(
                OrderMatchingStatus.OFFERING,
                Instant.now(),
                cursorNextAttemptAt,
                cursorMatchingId,
                PageRequest.of(0, properties.getBatchSize())
        );

        // Tìm Shipper cho từng đơn
        candidates.forEach(this::processCandidate);

        // Hết danh sách thì lần sau quét lại từ đầu
        if (candidates.size() < properties.getBatchSize()) {
            resetCursor();
        }
    }

    private void processCandidate(OrderMatchingDueCandidateProjection candidate) {
        try {
            // Tìm Shipper cho đơn này; lỗi thì ghi log rồi sang đơn kế tiếp
            matchingService.process(candidate.getOrderId());
        } catch (RuntimeException exception) {
            log.error("Order matching processing failed orderId={}", candidate.getOrderId(), exception);
        } finally {
            // Nhớ vị trí vừa xử lý, kể cả khi lỗi
            cursorNextAttemptAt = candidate.getNextAttemptAt();
            cursorMatchingId = candidate.getMatchingId();
        }
    }

    private void resetCursor() {
        cursorNextAttemptAt = Instant.EPOCH;
        cursorMatchingId = 0L;
    }
}
