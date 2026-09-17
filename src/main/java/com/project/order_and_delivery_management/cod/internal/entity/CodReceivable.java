package com.project.order_and_delivery_management.cod.internal.entity;

import com.project.order_and_delivery_management.core.constant.CodCollectionPayer;
import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.CodReceivableStatus;
import com.project.order_and_delivery_management.core.entity.BaseEntity;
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
import java.util.Objects;

@Entity
@Table(name = "cod_receivables")
@Getter
@Builder(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@FieldDefaults(level = AccessLevel.PRIVATE)
@SQLDelete(
        sql = "UPDATE cod_receivables SET is_deleted = true WHERE id = ?"
)
@SQLRestriction("is_deleted = false")
public class CodReceivable extends BaseEntity {

    @Column(name = "order_id", nullable = false)
    Long orderId;

    @Column(name = "owner_customer_id", nullable = false)
    Long ownerCustomerId;

    @Column(name = "receiver_customer_id")
    Long receiverCustomerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    CodReceivableStatus status;

    @Column(name = "expected_advance_amount", nullable = false)
    Long expectedAdvanceAmount;

    @Column(
            name = "expected_sender_collection_amount",
            nullable = false
    )
    Long expectedSenderCollectionAmount;

    @Column(
            name = "expected_receiver_collection_amount",
            nullable = false
    )
    Long expectedReceiverCollectionAmount;

    @Column(nullable = false, length = 3)
    String currency;

    @Column(name = "cancelled_at")
    Instant cancelledAt;

    public static CodReceivable create(
            Long orderId,
            Long ownerCustomerId,
            Long receiverCustomerId,
            Long expectedAdvanceAmount,
            Long expectedSenderCollectionAmount,
            Long expectedReceiverCollectionAmount,
            String currency
    ) {
        validateSnapshot(
                orderId,
                ownerCustomerId,
                expectedAdvanceAmount,
                expectedSenderCollectionAmount,
                expectedReceiverCollectionAmount,
                currency
        );

        return CodReceivable.builder()
                .orderId(orderId)
                .ownerCustomerId(ownerCustomerId)
                .receiverCustomerId(receiverCustomerId)
                .status(resolveInitialStatus(
                        expectedSenderCollectionAmount,
                        expectedReceiverCollectionAmount
                ))
                .expectedAdvanceAmount(expectedAdvanceAmount)
                .expectedSenderCollectionAmount(
                        expectedSenderCollectionAmount
                )
                .expectedReceiverCollectionAmount(
                        expectedReceiverCollectionAmount
                )
                .currency(currency)
                .build();
    }

    public void requireSameSnapshot(
            Long ownerCustomerId,
            Long receiverCustomerId,
            Long expectedAdvanceAmount,
            Long expectedSenderCollectionAmount,
            Long expectedReceiverCollectionAmount,
            String currency
    ) {
        boolean matches =
                Objects.equals(
                        this.ownerCustomerId,
                        ownerCustomerId
                )
                        && Objects.equals(
                        this.receiverCustomerId,
                        receiverCustomerId
                )
                        && Objects.equals(
                        this.expectedAdvanceAmount,
                        expectedAdvanceAmount
                )
                        && Objects.equals(
                        this.expectedSenderCollectionAmount,
                        expectedSenderCollectionAmount
                )
                        && Objects.equals(
                        this.expectedReceiverCollectionAmount,
                        expectedReceiverCollectionAmount
                )
                        && Objects.equals(
                        this.currency,
                        currency
                );

        if (!matches) {
            throw new IllegalStateException(
                    "COD receivable snapshot does not match "
                            + "the existing Order snapshot"
            );
        }
    }

    public boolean cancel(Instant cancelledAt) {
        if (status == CodReceivableStatus.CANCELLED) {
            return false;
        }

        if (status != CodReceivableStatus.PENDING_COLLECTION
                && status != CodReceivableStatus.NOT_REQUIRED) {
            throw new IllegalStateException(
                    "COD receivable cannot be cancelled from status "
                            + status
            );
        }

        if (cancelledAt == null) {
            throw new IllegalArgumentException(
                    "COD receivable cancellation time is required"
            );
        }

        status = CodReceivableStatus.CANCELLED;
        this.cancelledAt = cancelledAt;
        return true;
    }

    public void requireValidSnapshot() {
        validateSnapshot(orderId, ownerCustomerId, expectedAdvanceAmount,
                expectedSenderCollectionAmount, expectedReceiverCollectionAmount, currency);

        if (!BaseConstant.VND_CURRENCY.equals(currency)) {
            throw new IllegalStateException("COD receivable currency must be VND");
        }

        boolean senderPaysShipping = expectedSenderCollectionAmount > 0;
        boolean receiverPaysShipping = expectedReceiverCollectionAmount > expectedAdvanceAmount;
        if (senderPaysShipping && receiverPaysShipping) {
            throw new IllegalStateException(
                    "Shipping fee cannot be owed by both Sender and Receiver");
        }
    }

    public void requireOrder(Long orderId) {
        if (!Objects.equals(this.orderId, orderId)) {
            throw new IllegalStateException(
                    "COD receivable does not belong to the expected Order");
        }
    }

    public long calculateReturnOutboundShippingFee() {
        return Math.subtractExact(expectedReceiverCollectionAmount, expectedAdvanceAmount);
    }

    public void requireDeliveryMoneyState() {
        boolean allowed = status == CodReceivableStatus.NOT_REQUIRED
                || status == CodReceivableStatus.PENDING_COLLECTION
                || status == CodReceivableStatus.COLLECTION_IN_PROGRESS
                || status == CodReceivableStatus.COLLECTED;
        if (!allowed) {
            throw new IllegalStateException(
                    "Delivery money cannot be recorded for COD status " + status);
        }
    }

    public void startReturn() {
        requireDeliveryMoneyState();
        status = CodReceivableStatus.RETURNING;
    }

    public void completeReturn() {
        if (status != CodReceivableStatus.RETURNING) {
            throw new IllegalStateException(
                    "Only a returning COD receivable can complete return");
        }
        status = CodReceivableStatus.RETURNED;
    }

    private static CodReceivableStatus resolveInitialStatus(
            Long expectedSenderCollectionAmount,
            Long expectedReceiverCollectionAmount
    ) {
        long expectedCashCollectionAmount = Math.addExact(
                expectedSenderCollectionAmount,
                expectedReceiverCollectionAmount
        );

        return expectedCashCollectionAmount == 0
                ? CodReceivableStatus.NOT_REQUIRED
                : CodReceivableStatus.PENDING_COLLECTION;
    }

    private static void validateSnapshot(
            Long orderId,
            Long ownerCustomerId,
            Long expectedAdvanceAmount,
            Long expectedSenderCollectionAmount,
            Long expectedReceiverCollectionAmount,
            String currency
    ) {
        if (orderId == null || orderId <= 0) {
            throw new IllegalArgumentException(
                    "Order ID must be greater than zero"
            );
        }

        if (ownerCustomerId == null || ownerCustomerId <= 0) {
            throw new IllegalArgumentException(
                    "Owner Customer ID must be greater than zero"
            );
        }

        if (expectedAdvanceAmount == null
                || expectedAdvanceAmount < 0
                || expectedSenderCollectionAmount == null
                || expectedSenderCollectionAmount < 0
                || expectedReceiverCollectionAmount == null
                || expectedReceiverCollectionAmount < 0) {
            throw new IllegalArgumentException(
                    "COD expected amounts must not be negative"
            );
        }

        if (expectedReceiverCollectionAmount
                < expectedAdvanceAmount) {
            throw new IllegalArgumentException(
                    "Receiver collection cannot be lower "
                            + "than expected advance"
            );
        }

        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException(
                    "COD receivable currency is required"
            );
        }

        Math.addExact(
                expectedSenderCollectionAmount,
                expectedReceiverCollectionAmount
        );
    }

    public void requireCollectionState(
            boolean senderCollected,
            boolean receiverCollected
    ) {
        CodReceivableStatus expectedStatus =
                resolveCollectionStatus(senderCollected, receiverCollected);

        if (status != expectedStatus) {
            throw new IllegalStateException(
                    "COD receivable status does not match recorded collections"
            );
        }
    }

    public void markCollected(
            CodCollectionPayer payer,
            boolean senderCollected,
            boolean receiverCollected
    ) {
        requireCollectionState(senderCollected, receiverCollected);

        if (payer == null) {
            throw new IllegalArgumentException("COD collection payer is required");
        }

        switch (payer) {
            case SENDER -> {
                if (expectedSenderCollectionAmount == 0 || senderCollected) {
                    throw new IllegalStateException(
                            "Sender collection cannot be recorded again or with zero amount"
                    );
                }
                senderCollected = true;
            }
            case RECEIVER -> {
                if (expectedReceiverCollectionAmount == 0 || receiverCollected) {
                    throw new IllegalStateException(
                            "Receiver collection cannot be recorded again or with zero amount"
                    );
                }
                receiverCollected = true;
            }
        }

        status = resolveCollectionStatus(senderCollected, receiverCollected);
    }

    private CodReceivableStatus resolveCollectionStatus(
            boolean senderCollected,
            boolean receiverCollected
    ) {
        boolean senderRequired = expectedSenderCollectionAmount > 0;
        boolean receiverRequired = expectedReceiverCollectionAmount > 0;

        if ((!senderRequired && senderCollected)
                || (!receiverRequired && receiverCollected)) {
            throw new IllegalStateException(
                    "A collection exists for a zero-collection obligation"
            );
        }

        if (!senderRequired && !receiverRequired) {
            return CodReceivableStatus.NOT_REQUIRED;
        }

        if ((!senderRequired || senderCollected)
                && (!receiverRequired || receiverCollected)) {
            return CodReceivableStatus.COLLECTED;
        }

        if (senderCollected || receiverCollected) {
            return CodReceivableStatus.COLLECTION_IN_PROGRESS;
        }

        return CodReceivableStatus.PENDING_COLLECTION;
    }

    public void requirePickupHistoryState() {
        boolean allowed = switch (status) {
            case NOT_REQUIRED, PENDING_COLLECTION, COLLECTION_IN_PROGRESS,
                 COLLECTED, RETURNING, RETURNED -> true;
            case CANCELLED -> false;
        };

        if (!allowed) {
            throw new IllegalStateException(
                    "Pickup history is unavailable for COD status " + status);
        }
    }

}
