package com.project.order_and_delivery_management.payout.internal.service.withdrawal;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.WalletAccountType;
import com.project.order_and_delivery_management.core.constant.WalletReferenceType;
import com.project.order_and_delivery_management.payout.internal.entity.Withdrawal;
import com.project.order_and_delivery_management.payout.internal.model.PayoutResultAction;
import com.project.order_and_delivery_management.payout.internal.model.PayosPayoutResult;
import com.project.order_and_delivery_management.payout.internal.repository.WithdrawalRepository;
import com.project.order_and_delivery_management.payout.internal.service.payos.PayosPayoutResultInterpreter;
import com.project.order_and_delivery_management.wallet.api.dto.request.WalletPostingCommand;
import com.project.order_and_delivery_management.wallet.api.service.ShipperWalletPostingService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "payout",
        name = "enabled",
        havingValue = "true"
)
public class WithdrawalFinalizationTransactionalService {

    private final WithdrawalRepository withdrawalRepository;
    private final PayosPayoutResultInterpreter resultInterpreter;
    private final ShipperWalletPostingService walletPostingService;

    @Transactional
    public void applyProviderResult(
            Long withdrawalId,
            PayosPayoutResult result
    ) {
        Withdrawal withdrawal =
                lockWithdrawal(withdrawalId);

        if (!withdrawal.isOpen()) {
            return;
        }

        PayoutResultAction action =
                resultInterpreter.interpret(result);

        Instant observedAt = Instant.now();

        switch (action) {
            case KEEP_OPEN -> withdrawal.markProcessing(
                    result.providerPayoutId(),
                    result.providerTransactionId(),
                    result.providerReference(),
                    result.approvalState(),
                    result.transactionState(),
                    result.accountName(),
                    observedAt
            );

            case KEEP_UNKNOWN ->
                    withdrawal.markProviderUnknown(
                            result.providerPayoutId(),
                            result.providerTransactionId(),
                            result.providerReference(),
                            result.approvalState(),
                            result.transactionState(),
                            result.accountName(),
                            observedAt
                    );

            case SUCCEED -> {
                withdrawal.markSucceeded(
                        result.providerPayoutId(),
                        result.providerTransactionId(),
                        result.providerReference(),
                        result.approvalState(),
                        result.transactionState(),
                        result.accountName(),
                        observedAt
                );

                walletPostingService.captureHeld(
                        walletCommand(
                                withdrawal,
                                BaseConstant
                                        .WITHDRAWAL_CAPTURE_OPERATION_KEY_PREFIX,
                                observedAt
                        )
                );
            }

            case FAIL -> {
                withdrawal.markFailedFromProvider(
                        result.providerPayoutId(),
                        result.providerTransactionId(),
                        result.providerReference(),
                        result.approvalState(),
                        result.transactionState(),
                        result.accountName(),
                        observedAt
                );

                walletPostingService.releaseHeld(
                        walletCommand(
                                withdrawal,
                                BaseConstant
                                        .WITHDRAWAL_RELEASE_OPERATION_KEY_PREFIX,
                                observedAt
                        )
                );
            }
        }
    }

    @Transactional
    public void markSubmissionUnknown(Long withdrawalId) {
        Withdrawal withdrawal =
                lockWithdrawal(withdrawalId);

        if (withdrawal.isOpen()) {
            withdrawal.markSubmissionUnknown(
                    Instant.now()
            );
        }
    }

    @Transactional
    public void markSubmissionRejected(Long withdrawalId) {
        Withdrawal withdrawal =
                lockWithdrawal(withdrawalId);

        if (!withdrawal.isOpen()) {
            return;
        }

        Instant completedAt = Instant.now();
        withdrawal.markSubmissionRejected(completedAt);

        walletPostingService.releaseHeld(
                walletCommand(
                        withdrawal,
                        BaseConstant
                                .WITHDRAWAL_RELEASE_OPERATION_KEY_PREFIX,
                        completedAt
                )
        );
    }

    private Withdrawal lockWithdrawal(Long withdrawalId) {
        if (withdrawalId == null || withdrawalId <= 0) {
            throw new IllegalArgumentException(
                    "Withdrawal ID must be greater than zero"
            );
        }

        return withdrawalRepository
                .findByIdForUpdate(withdrawalId)
                .orElseThrow(() -> new IllegalStateException(
                        "Withdrawal for finalization does not exist"
                ));
    }

    private WalletPostingCommand walletCommand(
            Withdrawal withdrawal,
            String operationKeyPrefix,
            Instant occurredAt
    ) {
        return new WalletPostingCommand(
                withdrawal.getShipperId(),
                WalletAccountType.EARNINGS,
                withdrawal.getAmount(),
                withdrawal.getCurrency(),
                operationKeyPrefix + withdrawal.getId(),
                WalletReferenceType.WITHDRAWAL,
                withdrawal.getId(),
                occurredAt
        );
    }
}