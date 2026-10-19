package com.project.order_and_delivery_management.wallet.internal.entity;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.WalletAccountType;
import com.project.order_and_delivery_management.core.constant.WalletEntryType;
import com.project.order_and_delivery_management.core.constant.WalletReferenceType;
import com.project.order_and_delivery_management.core.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "shipper_wallet_entries")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ShipperWalletEntry extends BaseEntity {

    @Column(name = "wallet_id", nullable = false)
    private Long walletId;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_type", nullable = false, length = 20)
    private WalletAccountType accountType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private WalletEntryType type;

    @Column(nullable = false)
    private Long amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "available_delta", nullable = false)
    private Long availableDelta;

    @Column(name = "held_delta", nullable = false)
    private Long heldDelta;

    @Column(name = "available_balance_after", nullable = false)
    private Long availableBalanceAfter;

    @Column(name = "held_balance_after", nullable = false)
    private Long heldBalanceAfter;

    @Column(name = "operation_key", nullable = false, length = 100)
    private String operationKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "reference_type", nullable = false, length = 30)
    private WalletReferenceType referenceType;

    @Column(name = "reference_id", nullable = false)
    private Long referenceId;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    public static ShipperWalletEntry create(
            Long walletId,
            WalletAccountType accountType,
            WalletEntryType type,
            Long amount,
            String currency,
            Long availableBalanceAfter,
            Long heldBalanceAfter,
            String operationKey,
            WalletReferenceType referenceType,
            Long referenceId,
            Instant occurredAt
    ) {
        requireId(walletId, "Wallet ID");
        if (accountType == null) {
            throw new IllegalArgumentException(
                    "Wallet account type is required"
            );
        }
        requireAmount(amount);
        requireCurrency(currency);
        requireBalances(availableBalanceAfter, heldBalanceAfter);
        requireOperationKey(operationKey);

        if (type == null) {
            throw new IllegalArgumentException(
                    "Wallet entry type is required"
            );
        }
        if (referenceType == null) {
            throw new IllegalArgumentException(
                    "Wallet entry reference type is required"
            );
        }

        requireId(referenceId, "Wallet reference ID");

        if (occurredAt == null) {
            throw new IllegalArgumentException(
                    "Wallet entry occurrence time is required"
            );
        }

        ShipperWalletEntry entry = new ShipperWalletEntry();
        entry.walletId = walletId;
        entry.accountType = accountType;
        entry.type = type;
        entry.amount = amount;
        entry.currency = currency;
        entry.availableDelta = availableDelta(type, amount);
        entry.heldDelta = heldDelta(type, amount);
        entry.availableBalanceAfter = availableBalanceAfter;
        entry.heldBalanceAfter = heldBalanceAfter;
        entry.operationKey = operationKey.trim();
        entry.referenceType = referenceType;
        entry.referenceId = referenceId;
        entry.occurredAt = occurredAt;
        return entry;
    }

    public boolean matches(
            WalletAccountType accountType,
            WalletEntryType type,
            Long amount,
            String currency,
            WalletReferenceType referenceType,
            Long referenceId,
            Instant occurredAt
    ) {
        return this.accountType == accountType
                && this.type == type
                && Objects.equals(this.amount, amount)
                && Objects.equals(this.currency, currency)
                && this.referenceType == referenceType
                && Objects.equals(this.referenceId, referenceId)
                && Objects.equals(this.occurredAt, occurredAt);
    }

    private static long availableDelta(
            WalletEntryType type,
            Long amount
    ) {
        return switch (type) {
            case CREDIT_AVAILABLE, RELEASE_HOLD -> amount;
            case DEBIT_AVAILABLE, HOLD -> Math.negateExact(amount);
            case CAPTURE_HOLD -> 0L;
        };
    }

    private static long heldDelta(
            WalletEntryType type,
            Long amount
    ) {
        return switch (type) {
            case HOLD -> amount;
            case RELEASE_HOLD, CAPTURE_HOLD ->
                    Math.negateExact(amount);
            case CREDIT_AVAILABLE, DEBIT_AVAILABLE -> 0L;
        };
    }

    private static void requireBalances(
            Long availableBalanceAfter,
            Long heldBalanceAfter
    ) {
        if (availableBalanceAfter == null
                || availableBalanceAfter < 0
                || heldBalanceAfter == null
                || heldBalanceAfter < 0) {
            throw new IllegalArgumentException(
                    "Wallet balances after entry must not be negative"
            );
        }
    }

    private static void requireOperationKey(String operationKey) {
        if (operationKey == null
                || operationKey.isBlank()
                || operationKey.trim().length()
                > BaseConstant.WALLET_OPERATION_KEY_MAX_LENGTH) {
            throw new IllegalArgumentException(
                    "Wallet operation key is invalid"
            );
        }
    }

    private static void requireCurrency(String currency) {
        if (!BaseConstant.VND_CURRENCY.equals(currency)) {
            throw new IllegalArgumentException(
                    "Wallet entry currency must be VND"
            );
        }
    }

    private static void requireAmount(Long amount) {
        if (amount == null || amount <= 0) {
            throw new IllegalArgumentException(
                    "Wallet entry amount must be greater than zero"
            );
        }
    }

    private static void requireId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    fieldName + " must be greater than zero"
            );
        }
    }
}
