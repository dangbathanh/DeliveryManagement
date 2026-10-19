package com.project.order_and_delivery_management.payout.internal.entity;

import com.project.order_and_delivery_management.core.constant.RefundDisbursementStatus;
import com.project.order_and_delivery_management.core.constant.RefundProvider;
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
@Table(name = "refund_disbursements")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@SQLRestriction("is_deleted = false")
public class RefundDisbursement extends BaseEntity {

    @Column(name = "refund_id", nullable = false, unique = true)
    private Long refundId;

    @Column(
            name = "refund_account_id",
            nullable = false
    )
    private Long refundAccountId;

    @Column(
            name = "recipient_customer_id",
            nullable = false
    )
    private Long recipientCustomerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RefundDisbursementStatus status;

    @Column(nullable = false)
    private Long amount;

    @Column(nullable = false, length = 3)
    private String currency;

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
    @Column(nullable = false, length = 30)
    private RefundProvider provider;

    @Column(
            name = "provider_reference",
            nullable = false,
            unique = true,
            length = 100
    )
    private String providerReference;

    @Column(
            name = "provider_idempotency_key",
            nullable = false,
            unique = true,
            length = 100
    )
    private String providerIdempotencyKey;

    @Column(name = "provider_payout_id", length = 100)
    private String providerPayoutId;

    @Column(
            name = "provider_transaction_id",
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

    @Column(name = "manual_review_at")
    private Instant manualReviewAt;

    @Column(name = "manual_review_reason", length = 255)
    private String manualReviewReason;

    public static RefundDisbursement reserve(
            Long refundId,
            Long refundAccountId,
            Long recipientCustomerId,
            Long amount,
            String currency,
            String destinationBankBin,
            EncryptedPayoutValue encryptedAccountNumber,
            String destinationMaskedAccountNumber,
            String destinationAccountName,
            RefundProvider provider,
            String providerReference,
            String providerIdempotencyKey,
            Instant reservedAt
    ) {
        requirePositiveId(refundId, "Refund ID");
        requirePositiveId(
                refundAccountId,
                "Refund account ID"
        );
        requirePositiveId(
                recipientCustomerId,
                "Recipient Customer ID"
        );

        if (amount == null || amount <= 0) {
            throw new IllegalArgumentException(
                    "Refund disbursement amount must be positive"
            );
        }

        requireText(currency, "Currency");
        requireText(destinationBankBin, "Destination bank BIN");
        requireEncryptedValue(encryptedAccountNumber);
        requireText(
                destinationMaskedAccountNumber,
                "Destination masked account number"
        );
        requireText(
                providerReference,
                "Provider reference"
        );
        requireText(
                providerIdempotencyKey,
                "Provider idempotency key"
        );

        if (provider == null) {
            throw new IllegalArgumentException(
                    "Refund provider is required"
            );
        }

        if (reservedAt == null) {
            throw new IllegalArgumentException(
                    "Refund reservation time is required"
            );
        }

        RefundDisbursement disbursement =
                new RefundDisbursement();

        disbursement.refundId = refundId;
        disbursement.refundAccountId = refundAccountId;
        disbursement.recipientCustomerId =
                recipientCustomerId;
        disbursement.status =
                RefundDisbursementStatus.RESERVED;
        disbursement.amount = amount;
        disbursement.currency = currency;
        disbursement.destinationBankBin =
                destinationBankBin;
        disbursement.destinationAccountNumberCiphertext =
                encryptedAccountNumber.ciphertext();
        disbursement.destinationAccountNumberKeyId =
                encryptedAccountNumber.keyId();
        disbursement.destinationMaskedAccountNumber =
                destinationMaskedAccountNumber;
        disbursement.destinationAccountName =
                normalizeNullable(destinationAccountName);
        disbursement.provider = provider;
        disbursement.providerReference =
                providerReference;
        disbursement.providerIdempotencyKey =
                providerIdempotencyKey;
        disbursement.reservedAt = reservedAt;

        return disbursement;
    }

    public boolean matchesReservation(
            Long recipientCustomerId,
            Long amount,
            String currency
    ) {
        return Objects.equals(
                this.recipientCustomerId,
                recipientCustomerId
        ) && Objects.equals(this.amount, amount)
                && Objects.equals(this.currency, currency);
    }

    public boolean markSubmissionUnknown(
            Instant submittedAt
    ) {
        if (status == RefundDisbursementStatus
                .SUBMISSION_UNKNOWN) {
            return false;
        }

        requireOpen("mark submission unknown");
        requireObservedAt(submittedAt);

        status = RefundDisbursementStatus
                .SUBMISSION_UNKNOWN;
        recordSubmittedAt(submittedAt);
        lastReconciledAt = submittedAt;
        return true;
    }

    public boolean markProcessing(
            String providerPayoutId,
            String providerTransactionId,
            String providerApprovalState,
            String providerTransactionState,
            Instant observedAt
    ) {
        if (status == RefundDisbursementStatus.PROCESSING
                && sameProviderResult(
                providerPayoutId,
                providerTransactionId,
                providerApprovalState,
                providerTransactionState
        )) {
            lastReconciledAt = observedAt;
            return false;
        }

        requireOpen("mark processing");
        requireObservedAt(observedAt);

        status = RefundDisbursementStatus.PROCESSING;
        recordProviderResult(
                providerPayoutId,
                providerTransactionId,
                providerApprovalState,
                providerTransactionState
        );
        recordSubmittedAt(observedAt);
        lastReconciledAt = observedAt;
        return true;
    }

    public boolean markSucceeded(
            String providerPayoutId,
            String providerTransactionId,
            String providerApprovalState,
            String providerTransactionState,
            Instant completedAt
    ) {
        if (status == RefundDisbursementStatus.SUCCEEDED) {
            return false;
        }

        requireOpen("mark succeeded");
        requireObservedAt(completedAt);

        status = RefundDisbursementStatus.SUCCEEDED;
        recordProviderResult(
                providerPayoutId,
                providerTransactionId,
                providerApprovalState,
                providerTransactionState
        );
        recordSubmittedAt(completedAt);
        this.completedAt = completedAt;
        lastReconciledAt = completedAt;
        manualReviewAt = null;
        manualReviewReason = null;
        return true;
    }

    public boolean markManualReview(
            String reason,
            Instant reviewedAt
    ) {
        if (status == RefundDisbursementStatus
                .MANUAL_REVIEW) {
            return false;
        }

        requireOpen("mark manual review");
        requireText(reason, "Manual review reason");
        requireObservedAt(reviewedAt);

        status = RefundDisbursementStatus.MANUAL_REVIEW;
        manualReviewAt = reviewedAt;
        manualReviewReason = reason;
        lastReconciledAt = reviewedAt;
        return true;
    }

    public void recordReconciliationAttempt(
            Instant reconciledAt
    ) {
        requireOpen("record reconciliation");
        requireObservedAt(reconciledAt);
        lastReconciledAt = reconciledAt;
    }

    private void recordProviderResult(
            String providerPayoutId,
            String providerTransactionId,
            String providerApprovalState,
            String providerTransactionState
    ) {
        this.providerPayoutId =
                normalizeNullable(providerPayoutId);
        this.providerTransactionId =
                normalizeNullable(providerTransactionId);
        this.providerApprovalState =
                normalizeNullable(providerApprovalState);
        this.providerTransactionState =
                normalizeNullable(providerTransactionState);
    }

    private boolean sameProviderResult(
            String providerPayoutId,
            String providerTransactionId,
            String providerApprovalState,
            String providerTransactionState
    ) {
        return Objects.equals(
                this.providerPayoutId,
                normalizeNullable(providerPayoutId)
        ) && Objects.equals(
                this.providerTransactionId,
                normalizeNullable(providerTransactionId)
        ) && Objects.equals(
                this.providerApprovalState,
                normalizeNullable(providerApprovalState)
        ) && Objects.equals(
                this.providerTransactionState,
                normalizeNullable(providerTransactionState)
        );
    }

    private void recordSubmittedAt(Instant observedAt) {
        if (submittedAt == null) {
            submittedAt = observedAt;
        }
    }

    private void requireOpen(String action) {
        if (!status.isOpen()) {
            throw new IllegalStateException(
                    "Cannot " + action
                            + " from disbursement status "
                            + status
            );
        }
    }

    private void requireObservedAt(Instant observedAt) {
        if (observedAt == null
                || observedAt.isBefore(reservedAt)) {
            throw new IllegalArgumentException(
                    "Provider observation time is invalid"
            );
        }
    }

    private static String normalizeNullable(
            String value
    ) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private static void requireEncryptedValue(
            EncryptedPayoutValue encryptedValue
    ) {
        if (encryptedValue == null) {
            throw new IllegalArgumentException(
                    "Encrypted account number is required"
            );
        }

        requireText(
                encryptedValue.ciphertext(),
                "Account number ciphertext"
        );
        requireText(
                encryptedValue.keyId(),
                "Account number key ID"
        );
    }

    private static void requirePositiveId(
            Long id,
            String fieldName
    ) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    fieldName + " must be greater than zero"
            );
        }
    }

    private static void requireText(
            String value,
            String fieldName
    ) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " is required"
            );
        }
    }
}