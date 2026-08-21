package com.project.order_and_delivery_management.payment.internal.service;

import com.project.order_and_delivery_management.core.constant.PaymentAttemptStatus;
import com.project.order_and_delivery_management.core.exception.PaymentProviderException;
import com.project.order_and_delivery_management.payment.internal.config.PaymentReconciliationProperties;
import com.project.order_and_delivery_management.payment.internal.model.PaymentAttemptReservation;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentAttemptRepository;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentReconciliationCandidateProjection;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentReconciliationBatchService {

    private final PaymentAttemptRepository attemptRepository;
    private final PaymentReconciliationProperties properties;
    private final PaymentReconciliationCandidateService candidateService;
    private final PaymentAttemptReconciliationService
            attemptReconciliationService;

    private Instant cursorExpiresAt = Instant.EPOCH;
    private Long cursorAttemptId = 0L;

    /*
     * synchronized ngăn hai lượt batch chạy chồng trong cùng JVM.
     * Service không mở transaction bao quanh batch hoặc provider HTTP query.
     */
    public synchronized void reconcileDueAttempts() {
        Instant cutoff = Instant.now();

        List<PaymentReconciliationCandidateProjection> candidates =
                attemptRepository.findDueReconciliationCandidatesAfter(
                        List.of(
                                PaymentAttemptStatus.CREATED,
                                PaymentAttemptStatus.PENDING
                        ),
                        cutoff,
                        cursorExpiresAt,
                        cursorAttemptId,
                        PageRequest.of(0, properties.getBatchSize())
                );

        /*
         * Đã đi hết keyset hiện tại. Lượt kế tiếp bắt đầu lại từ đầu
         * để các attempt vẫn còn mở tiếp tục được reconciliation.
         */
        if (candidates.isEmpty()) {
            cursorExpiresAt = Instant.EPOCH;
            cursorAttemptId = 0L;
            return;
        }

        for (PaymentReconciliationCandidateProjection candidate
                : candidates) {
            reconcileCandidate(candidate, cutoff);
        }
    }

    private void reconcileCandidate(
            PaymentReconciliationCandidateProjection candidate,
            Instant cutoff
    ) {
        try {
            Optional<PaymentAttemptReservation> reservation =
                    candidateService.prepare(
                            candidate.getAttemptId(),
                            cutoff
                    );

            if (reservation.isEmpty()) {
                return;
            }

            attemptReconciliationService.reconcile(
                    reservation.get()
            );
        } catch (PaymentProviderException exception) {
            /*
             * Không log exception message, payload, response hoặc signature
             * của provider.
             */
            log.warn(
                    "Payment reconciliation provider request failed attemptId={} outcomeUncertain={}",
                    candidate.getAttemptId(),
                    exception.isOutcomeUncertain()
            );
        } catch (RuntimeException exception) {
            log.error(
                    "Payment reconciliation candidate failed attemptId={}",
                    candidate.getAttemptId(),
                    exception
            );
        } finally {
            /*
             * Candidate lỗi vẫn phải nhường cursor cho candidate phía sau.
             */
            cursorExpiresAt = candidate.getExpiresAt();
            cursorAttemptId = candidate.getAttemptId();
        }
    }

}