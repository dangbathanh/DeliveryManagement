package com.project.order_and_delivery_management.payout.internal.service.withdrawal;

import com.project.order_and_delivery_management.payout.internal.entity.Withdrawal;
import com.project.order_and_delivery_management.payout.internal.model.PayosPayoutSubmission;
import com.project.order_and_delivery_management.payout.internal.model.WithdrawalReconciliationTarget;
import com.project.order_and_delivery_management.payout.internal.repository.WithdrawalRepository;
import com.project.order_and_delivery_management.payout.internal.service.security.PayoutEncryptionContext;
import com.project.order_and_delivery_management.payout.internal.service.security.PayoutEncryptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "payout",
        name = "enabled",
        havingValue = "true"
)
public class WithdrawalSubmissionService {

    private final WithdrawalRepository withdrawalRepository;
    private final PayoutEncryptionService encryptionService;

    @Transactional(readOnly = true)
    public PayosPayoutSubmission load(Long withdrawalId) {
        Withdrawal withdrawal =
                loadOpenWithdrawal(withdrawalId);

        return toSubmission(withdrawal);
    }

    @Transactional(readOnly = true)
    public Optional<WithdrawalReconciliationTarget>
    prepareReconciliation(
            Long withdrawalId,
            Instant cutoff
    ) {
        if (cutoff == null) {
            throw new IllegalArgumentException(
                    "Reconciliation cutoff is required"
            );
        }

        Withdrawal withdrawal = withdrawalRepository
                .findById(withdrawalId)
                .orElse(null);

        if (withdrawal == null || !withdrawal.isOpen()) {
            return Optional.empty();
        }

        Instant previousAttempt =
                withdrawal.getLastReconciledAt() != null
                        ? withdrawal.getLastReconciledAt()
                        : withdrawal.getCreatedAt();

        if (previousAttempt == null
                || previousAttempt.isAfter(cutoff)) {
            return Optional.empty();
        }

        return Optional.of(
                new WithdrawalReconciliationTarget(
                        withdrawal.getId(),
                        withdrawal.getProviderPayoutId(),
                        toSubmission(withdrawal)
                )
        );
    }

    private Withdrawal loadOpenWithdrawal(Long withdrawalId) {
        if (withdrawalId == null || withdrawalId <= 0) {
            throw new IllegalArgumentException(
                    "Withdrawal ID must be greater than zero"
            );
        }

        Withdrawal withdrawal = withdrawalRepository
                .findById(withdrawalId)
                .orElseThrow(() -> new IllegalStateException(
                        "Withdrawal for submission does not exist"
                ));

        if (!withdrawal.isOpen()) {
            throw new IllegalStateException(
                    "Terminal Withdrawal cannot be submitted"
            );
        }

        return withdrawal;
    }

    private PayosPayoutSubmission toSubmission(
            Withdrawal withdrawal
    ) {
        String accountNumber = encryptionService.decrypt(
                withdrawal
                        .getDestinationAccountNumberCiphertext(),
                withdrawal
                        .getDestinationAccountNumberKeyId(),
                PayoutEncryptionContext.forWithdrawal(
                        withdrawal.getProviderReference()
                )
        );

        return new PayosPayoutSubmission(
                withdrawal.getId(),
                withdrawal.getProviderReference(),
                withdrawal.getAmount(),
                withdrawal.getDestinationBankBin(),
                accountNumber
        );
    }
}