package com.project.order_and_delivery_management.payment.internal.service;

import com.project.order_and_delivery_management.order.api.dto.response.OnlinePaymentExpiryCandidate;
import com.project.order_and_delivery_management.order.api.service.OnlinePaymentOrderService;
import com.project.order_and_delivery_management.payment.internal.config.PaymentReconciliationProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderPaymentExpiryBatchService {

    private final OnlinePaymentOrderService orderService;
    private final PaymentReconciliationProperties properties;
    private final OrderPaymentExpiryTransactionalService
            expiryTransactionalService;

    private Instant cursorPaymentDueAt = Instant.EPOCH;
    private Long cursorOrderId = 0L;

    /*
     * synchronized ngăn hai lượt scan chạy chồng trong cùng JVM.
     * Batch không mở transaction bao quanh toàn bộ candidate list.
     */
    public synchronized void expireDueOrders() {
        Instant cutoff = Instant.now();

        List<OnlinePaymentExpiryCandidate> candidates =
                orderService
                        .findDueOnlinePaymentExpiryCandidatesAfter(
                                cutoff,
                                cursorPaymentDueAt,
                                cursorOrderId,
                                properties.getBatchSize()
                        );

        /*
         * Đã đi hết keyset hiện tại. Lượt kế tiếp bắt đầu lại từ đầu
         * để các Order bị skip do Payment/Attempt còn mở được xét lại.
         */
        if (candidates.isEmpty()) {
            cursorPaymentDueAt = Instant.EPOCH;
            cursorOrderId = 0L;
            return;
        }

        for (OnlinePaymentExpiryCandidate candidate : candidates) {
            expireCandidate(candidate, cutoff);
        }
    }

    private void expireCandidate(
            OnlinePaymentExpiryCandidate candidate,
            Instant cutoff
    ) {
        try {
            expiryTransactionalService.expireIfEligible(
                    candidate.orderId(),
                    candidate.paymentDueAt(),
                    cutoff
            );
        } catch (RuntimeException exception) {
            log.error(
                    "Online payment Order expiry candidate failed orderId={}",
                    candidate.orderId(),
                    exception
            );
        } finally {
            /*
             * Candidate lỗi hoặc bị skip vẫn phải nhường cursor
             * cho candidate phía sau.
             */
            cursorPaymentDueAt = candidate.paymentDueAt();
            cursorOrderId = candidate.orderId();
        }
    }
}