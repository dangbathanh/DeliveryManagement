package com.project.order_and_delivery_management.payment.internal.entity;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.PaymentAttemptStatus;
import com.project.order_and_delivery_management.core.constant.PaymentProvider;
import com.project.order_and_delivery_management.core.entity.BaseEntity;
import com.project.order_and_delivery_management.core.util.TextNormalizer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;

@Entity
@Table(name = "payment_attempts")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@SQLDelete(
        sql = "UPDATE payment_attempts SET is_deleted = true WHERE id = ?"
)
@SQLRestriction("is_deleted = false")
public class PaymentAttempt extends BaseEntity {

    @Column(name = "payment_id")
    Long paymentId;

    @Column(name = "wallet_top_up_id")
    Long walletTopUpId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    PaymentProvider provider;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    PaymentAttemptStatus status;

    @Column(
            name = "idempotency_key",
            nullable = false,
            length = 100
    )
    String idempotencyKey;

    @Column(name = "provider_payment_link_id", length = 64)
    String providerPaymentLinkId;

    @Column(
            name = "provider_transaction_id",
            length = 100
    )
    String providerTransactionId;

    @Column(name = "checkout_url", columnDefinition = "TEXT")
    String checkoutUrl;

    @Column(name = "provider_result_code", length = 20)
    String providerResultCode;

    @Column(
            name = "provider_message",
            length = BaseConstant.PAYMENT_PROVIDER_MESSAGE_MAX_LENGTH
    )
    String providerMessage;

    @Column(name = "expires_at", nullable = false)
    Instant expiresAt;

    @Column(name = "completed_at")
    Instant completedAt;

    public void markPending(
            String providerPaymentLinkId,
            String checkoutUrl,
            Instant checkoutExpiresAt
    ) {
        if (status != PaymentAttemptStatus.CREATED) {
            throw new IllegalStateException(
                    "Attempt cannot become pending from status " + status
            );
        }

        String normalizedPaymentLinkId =
                TextNormalizer.trimToNull(providerPaymentLinkId);

        if (normalizedPaymentLinkId == null
                || normalizedPaymentLinkId.length() > 64) {
            throw new IllegalArgumentException(
                    "Provider payment link ID is invalid"
            );
        }

        if (checkoutUrl == null || checkoutUrl.isBlank()) {
            throw new IllegalArgumentException(
                    "Checkout URL is required"
            );
        }

        if (checkoutExpiresAt == null) {
            throw new IllegalArgumentException(
                    "Checkout expiry is required"
            );
        }

        status = PaymentAttemptStatus.PENDING;
        this.providerPaymentLinkId = normalizedPaymentLinkId;
        this.checkoutUrl = checkoutUrl.trim();
        expiresAt = checkoutExpiresAt;
    }

    public boolean markSucceeded(
            String providerTransactionId,
            String resultCode,
            Instant completedAt
    ) {
        if (status == PaymentAttemptStatus.SUCCEEDED) {
            return false;
        }

        if (status != PaymentAttemptStatus.CREATED
                && status != PaymentAttemptStatus.PENDING
                && status != PaymentAttemptStatus.FAILED
                && status != PaymentAttemptStatus.EXPIRED) {
            throw new IllegalStateException(
                    "Attempt cannot succeed from status " + status
            );
        }
        requireCompletedAt(completedAt);

        if (providerTransactionId == null
                || providerTransactionId.isBlank()) {
            throw new IllegalArgumentException(
                    "Provider transaction ID is required"
            );
        }

        status = PaymentAttemptStatus.SUCCEEDED;
        this.providerTransactionId =
                providerTransactionId.trim();
        providerResultCode =
                requireProviderResultCode(resultCode);
        this.completedAt = completedAt;
        return true;
    }

    public boolean markFailed(
            String resultCode,
            String providerMessage,
            Instant completedAt
    ) {
        if (status == PaymentAttemptStatus.FAILED) {
            return false;
        }

        requireNonTerminal("fail");
        requireCompletedAt(completedAt);

        status = PaymentAttemptStatus.FAILED;
        providerResultCode =
                requireProviderResultCode(resultCode);
        this.providerMessage =
                TextNormalizer.trimToNullAndTruncate(
                        providerMessage,
                        BaseConstant.PAYMENT_PROVIDER_MESSAGE_MAX_LENGTH
                );
        this.completedAt = completedAt;
        return true;
    }

    public boolean markExpired(
            String resultCode,
            String providerMessage,
            Instant completedAt
    ) {
        if (status == PaymentAttemptStatus.EXPIRED) {
            return false;
        }

        requireNonTerminal("expire");
        requireCompletedAt(completedAt);

        status = PaymentAttemptStatus.EXPIRED;
        providerResultCode =
                requireProviderResultCode(resultCode);
        this.providerMessage =
                TextNormalizer.trimToNullAndTruncate(
                        providerMessage,
                        BaseConstant.PAYMENT_PROVIDER_MESSAGE_MAX_LENGTH
                );
        this.completedAt = completedAt;
        return true;
    }

    private String requireProviderResultCode(
            String resultCode
    ) {
        String normalized =
                TextNormalizer.trimToNull(resultCode);

        if (normalized == null
                || normalized.length() > 20) {
            throw new IllegalArgumentException(
                    "Provider result code is invalid"
            );
        }

        return normalized;
    }

    public boolean isNonTerminal() {
        return status == PaymentAttemptStatus.CREATED
                || status == PaymentAttemptStatus.PENDING;
    }

    private void requireNonTerminal(String transition) {
        if (!isNonTerminal()) {
            throw new IllegalStateException(
                    "Attempt cannot " + transition
                            + " from status " + status
            );
        }
    }

    private void requireCompletedAt(Instant completedAt) {
        if (completedAt == null) {
            throw new IllegalArgumentException(
                    "Attempt completion time is required"
            );
        }
    }

}