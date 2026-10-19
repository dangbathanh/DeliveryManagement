package com.project.order_and_delivery_management.payout.internal.entity;

import com.project.order_and_delivery_management.core.constant.PayoutProvider;
import com.project.order_and_delivery_management.core.constant.WithdrawalStatus;
import com.project.order_and_delivery_management.core.entity.BaseEntity;
import com.project.order_and_delivery_management.payout.internal.model.EncryptedPayoutValue;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "withdrawals")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@SQLRestriction("is_deleted = false")
public class Withdrawal extends BaseEntity {

    private static final short OPEN_SLOT = 1;

    @Column(name = "shipper_id", nullable = false)
    private Long shipperId;

    @Column(name = "payout_account_id", nullable = false)
    private Long payoutAccountId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private WithdrawalStatus status;

    @Column(nullable = false)
    private Long amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(
            name = "request_idempotency_key",
            nullable = false,
            length = 100
    )
    private String requestIdempotencyKey;

    @Column(name = "open_slot")
    private Short openSlot;

    @Column(
            name = "destination_bank_bin",
            nullable = false,
            length = 20
    )
    private String destinationBankBin;

    @Column(
            name = "destination_account_number_ciphertext",
            nullable = false,
            length = 1_024
    )
    private String destinationAccountNumberCiphertext;

    @Column(
            name = "destination_account_number_key_id",
            nullable = false,
            length = 50
    )
    private String destinationAccountNumberKeyId;

    @Column(
            name = "destination_masked_account_number",
            nullable = false,
            length = 32
    )
    private String destinationMaskedAccountNumber;

    @Column(
            name = "destination_account_name",
            length = 255
    )
    private String destinationAccountName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PayoutProvider provider;

    @Column(
            name = "provider_reference",
            nullable = false,
            unique = true,
            length = 100
    )
    private String providerReference;

    @Column(
            name = "provider_payout_id",
            unique = true,
            length = 100
    )
    private String providerPayoutId;

    @Column(
            name = "provider_transaction_id",
            unique = true,
            length = 100
    )
    private String providerTransactionId;

    @Column(
            name = "provider_approval_state",
            length = 50
    )
    private String providerApprovalState;

    @Column(
            name = "provider_transaction_state",
            length = 50
    )
    private String providerTransactionState;

    @Column(name = "reserved_at", nullable = false)
    private Instant reservedAt;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "last_reconciled_at")
    private Instant lastReconciledAt;

    public static Withdrawal reserve(
            Long shipperId,
            Long payoutAccountId,
            Long amount,
            String currency,
            String requestIdempotencyKey,
            String destinationBankBin,
            EncryptedPayoutValue encryptedDestination,
            String destinationMaskedAccountNumber,
            String destinationAccountName,
            String providerReference,
            Instant reservedAt
    ) {
        requirePositive(shipperId, "Shipper ID");
        requirePositive(
                payoutAccountId,
                "Payout Account ID"
        );
        requirePositive(amount, "Withdrawal amount");
        requireText(currency, "Currency");
        requireText(
                requestIdempotencyKey,
                "Request idempotency key"
        );
        requireText(
                destinationBankBin,
                "Destination bank BIN"
        );
        requireEncryptedDestination(encryptedDestination);
        requireText(
                destinationMaskedAccountNumber,
                "Destination masked account number"
        );
        requireText(
                providerReference,
                "Provider reference"
        );

        if (reservedAt == null) {
            throw new IllegalArgumentException(
                    "Withdrawal reservation time is required"
            );
        }

        Withdrawal withdrawal = new Withdrawal();
        withdrawal.shipperId = shipperId;
        withdrawal.payoutAccountId = payoutAccountId;
        withdrawal.status = WithdrawalStatus.RESERVED;
        withdrawal.amount = amount;
        withdrawal.currency = currency;
        withdrawal.requestIdempotencyKey =
                requestIdempotencyKey;
        withdrawal.openSlot = OPEN_SLOT;

        withdrawal.destinationBankBin =
                destinationBankBin;
        withdrawal.destinationAccountNumberCiphertext =
                encryptedDestination.ciphertext();
        withdrawal.destinationAccountNumberKeyId =
                encryptedDestination.keyId();
        withdrawal.destinationMaskedAccountNumber =
                destinationMaskedAccountNumber;
        withdrawal.destinationAccountName =
                normalizeNullable(destinationAccountName);

        withdrawal.provider = PayoutProvider.PAYOS;
        withdrawal.providerReference = providerReference;
        withdrawal.reservedAt = reservedAt;

        return withdrawal;
    }

    public boolean matchesReplay(Long replayAmount) {
        return amount.equals(replayAmount);
    }

    public boolean isOpen() {
        return status.isOpen();
    }

    public void markSubmissionUnknown(Instant attemptedAt) {
        requireOpenStatus();
        requireTime(attemptedAt, "Submission attempt time");

        if (status != WithdrawalStatus.PROCESSING) {
            status = WithdrawalStatus.SUBMISSION_UNKNOWN;
        }

        recordSubmissionTime(attemptedAt);
        lastReconciledAt = attemptedAt;
    }

    public void markProviderUnknown(
            String payoutId,
            String transactionId,
            String reference,
            String approvalState,
            String transactionState,
            String accountName,
            Instant observedAt
    ) {
        requireOpenStatus();

        bindProviderEvidence(
                payoutId,
                transactionId,
                reference,
                approvalState,
                transactionState,
                accountName
        );

        if (status != WithdrawalStatus.PROCESSING) {
            status = WithdrawalStatus.SUBMISSION_UNKNOWN;
        }

        recordSubmissionTime(observedAt);
        lastReconciledAt = observedAt;
    }

    public void markProcessing(
            String payoutId,
            String transactionId,
            String reference,
            String approvalState,
            String transactionState,
            String accountName,
            Instant observedAt
    ) {
        requireOpenStatus();

        bindProviderEvidence(
                payoutId,
                transactionId,
                reference,
                approvalState,
                transactionState,
                accountName
        );

        status = WithdrawalStatus.PROCESSING;
        recordSubmissionTime(observedAt);
        lastReconciledAt = observedAt;
    }

    public void markSucceeded(
            String payoutId,
            String transactionId,
            String reference,
            String approvalState,
            String transactionState,
            String accountName,
            Instant completedAt
    ) {
        requireOpenStatus();

        bindProviderEvidence(
                payoutId,
                transactionId,
                reference,
                approvalState,
                transactionState,
                accountName
        );

        status = WithdrawalStatus.SUCCEEDED;
        openSlot = null;

        recordSubmissionTime(completedAt);
        this.completedAt = completedAt;
        lastReconciledAt = completedAt;
    }

    public void markFailedFromProvider(
            String payoutId,
            String transactionId,
            String reference,
            String approvalState,
            String transactionState,
            String accountName,
            Instant completedAt
    ) {
        requireOpenStatus();

        bindProviderEvidence(
                payoutId,
                transactionId,
                reference,
                approvalState,
                transactionState,
                accountName
        );

        markFailed(completedAt);
    }

    public void markSubmissionRejected(Instant completedAt) {
        requireOpenStatus();
        markFailed(completedAt);
    }

    private void markFailed(Instant completedAt) {
        requireTime(completedAt, "Withdrawal completion time");

        status = WithdrawalStatus.FAILED;
        openSlot = null;

        recordSubmissionTime(completedAt);
        this.completedAt = completedAt;
        lastReconciledAt = completedAt;
    }

    private void bindProviderEvidence(
            String payoutId,
            String transactionId,
            String reference,
            String approvalState,
            String transactionState,
            String accountName
    ) {
        requireText(payoutId, "Provider payout ID");
        requireText(
                transactionId,
                "Provider transaction ID"
        );
        requireText(reference, "Provider reference");
        requireText(
                approvalState,
                "Provider approval state"
        );
        requireText(
                transactionState,
                "Provider transaction state"
        );

        if (!Objects.equals(providerReference, reference)) {
            throw new IllegalStateException(
                    "Provider reference does not match Withdrawal"
            );
        }

        if (providerPayoutId != null
                && !Objects.equals(
                providerPayoutId,
                payoutId
        )) {
            throw new IllegalStateException(
                    "Provider payout ID changed"
            );
        }

        if (providerTransactionId != null
                && !Objects.equals(
                providerTransactionId,
                transactionId
        )) {
            throw new IllegalStateException(
                    "Provider transaction ID changed"
            );
        }

        providerPayoutId = payoutId;
        providerTransactionId = transactionId;
        providerApprovalState = approvalState;
        providerTransactionState = transactionState;

        String normalizedAccountName =
                normalizeNullable(accountName);

        if (normalizedAccountName != null) {
            destinationAccountName =
                    normalizedAccountName;
        }
    }

    private void requireOpenStatus() {
        if (!status.isOpen()) {
            throw new IllegalStateException(
                    "Withdrawal is already terminal"
            );
        }
    }

    private void recordSubmissionTime(Instant attemptedAt) {
        requireTime(attemptedAt, "Submission attempt time");

        if (submittedAt == null) {
            submittedAt = attemptedAt;
        }
    }

    private static void requireTime(
            Instant value,
            String name
    ) {
        if (value == null) {
            throw new IllegalArgumentException(
                    name + " is required"
            );
        }
    }

    private static void requireEncryptedDestination(
            EncryptedPayoutValue encryptedDestination
    ) {
        if (encryptedDestination == null) {
            throw new IllegalArgumentException(
                    "Encrypted destination is required"
            );
        }

        requireText(
                encryptedDestination.ciphertext(),
                "Destination ciphertext"
        );

        requireText(
                encryptedDestination.keyId(),
                "Destination key ID"
        );
    }

    private static void requirePositive(
            Long value,
            String name
    ) {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException(
                    name + " must be greater than zero"
            );
        }
    }

    private static void requireText(
            String value,
            String name
    ) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    name + " is required"
            );
        }
    }

    private static String normalizeNullable(String value) {
        if (value == null) {
            return null;
        }

        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }
}