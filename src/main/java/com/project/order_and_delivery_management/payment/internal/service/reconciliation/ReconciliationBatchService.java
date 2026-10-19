package com.project.order_and_delivery_management.payment.internal.service.reconciliation;

import com.project.order_and_delivery_management.core.constant.PaymentAttemptStatus;
import com.project.order_and_delivery_management.core.exception.PaymentProviderException;
import com.project.order_and_delivery_management.payment.internal.config.PaymentReconciliationProperties;
import com.project.order_and_delivery_management.payment.internal.model.PaymentAttemptReservation;
import com.project.order_and_delivery_management.payment.internal.model.WalletTopUpAttemptReservation;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentAttemptRepository;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentAttemptRoutingProjection;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentReconciliationCandidateProjection;
import com.project.order_and_delivery_management.payment.internal.service.wallettopup.AttemptReconciliationService;
import com.project.order_and_delivery_management.payment.internal.service.wallettopup.ReconciliationCandidateService;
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
public class ReconciliationBatchService {

    private final PaymentAttemptRepository attemptRepository;
    private final PaymentReconciliationProperties properties;

    private final com.project.order_and_delivery_management.payment.internal.service.shippingfee.ReconciliationCandidateService
            shippingFeeCandidateService;

    private final com.project.order_and_delivery_management.payment.internal.service.shippingfee.AttemptReconciliationService
            shippingFeeReconciliationService;

    private final ReconciliationCandidateService
            walletTopUpCandidateService;

    private final AttemptReconciliationService
            walletTopUpReconciliationService;

    private Instant cursorExpiresAt = Instant.EPOCH;
    private Long cursorAttemptId = 0L;

    /*
     * synchronized ngăn hai lượt batch chạy chồng trong cùng JVM.
     * Không mở transaction quanh batch hoặc provider HTTP.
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
                        PageRequest.of(
                                0,
                                properties.getBatchSize()
                        )
                );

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
            PaymentAttemptRoutingProjection routing =
                    attemptRepository
                            .findRoutingByAttemptId(
                                    candidate.getAttemptId()
                            )
                            .orElse(null);

            if (routing == null) {
                return;
            }

            if (isShippingFeeRouting(routing)) {
                reconcileShippingFee(
                        candidate.getAttemptId(),
                        cutoff
                );
                return;
            }

            if (isWalletTopUpRouting(routing)) {
                reconcileWalletTopUp(
                        candidate.getAttemptId(),
                        cutoff
                );
                return;
            }

            throw new IllegalStateException(
                    "Reconciliation candidate routing is invalid"
            );
        } catch (PaymentProviderException exception) {
            /*
             * Không log provider payload, signature hoặc response.
             */
            log.warn(
                    "Payment reconciliation provider request failed"
                            + " attemptId={} outcomeUncertain={}",
                    candidate.getAttemptId(),
                    exception.isOutcomeUncertain()
            );
        } catch (RuntimeException exception) {
            log.error(
                    "Payment reconciliation candidate failed"
                            + " attemptId={}",
                    candidate.getAttemptId(),
                    exception
            );
        } finally {
            /*
             * Candidate lỗi vẫn nhường cursor cho candidate sau.
             */
            cursorExpiresAt = candidate.getExpiresAt();
            cursorAttemptId = candidate.getAttemptId();
        }
    }

    private void reconcileShippingFee(
            Long attemptId,
            Instant cutoff
    ) {
        Optional<PaymentAttemptReservation> reservation =
                shippingFeeCandidateService.prepare(
                        attemptId,
                        cutoff
                );

        reservation.ifPresent(
                shippingFeeReconciliationService::reconcile
        );
    }

    private void reconcileWalletTopUp(
            Long attemptId,
            Instant cutoff
    ) {
        Optional<WalletTopUpAttemptReservation> reservation =
                walletTopUpCandidateService.prepare(
                        attemptId,
                        cutoff
                );

        reservation.ifPresent(
                walletTopUpReconciliationService::reconcile
        );
    }

    private boolean isShippingFeeRouting(
            PaymentAttemptRoutingProjection routing
    ) {
        return routing.getOrderId() != null
                && routing.getPaymentId() != null
                && routing.getWalletTopUpId() == null;
    }

    private boolean isWalletTopUpRouting(
            PaymentAttemptRoutingProjection routing
    ) {
        return routing.getOrderId() == null
                && routing.getPaymentId() == null
                && routing.getWalletTopUpId() != null;
    }
}