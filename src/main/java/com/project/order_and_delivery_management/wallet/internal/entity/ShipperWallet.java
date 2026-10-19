package com.project.order_and_delivery_management.wallet.internal.entity;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.WalletAccountType;
import com.project.order_and_delivery_management.core.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "shipper_wallets")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ShipperWallet extends BaseEntity {

    @Column(name = "shipper_id", nullable = false, unique = true)
    private Long shipperId;

    @Column(name = "earnings_available_balance", nullable = false)
    private Long earningsAvailableBalance;

    @Column(name = "earnings_held_balance", nullable = false)
    private Long earningsHeldBalance;

    @Column(name = "operating_available_balance", nullable = false)
    private Long operatingAvailableBalance;

    @Column(name = "operating_held_balance", nullable = false)
    private Long operatingHeldBalance;

    @Column(nullable = false, length = 3)
    private String currency;

    public static ShipperWallet create(Long shipperId) {
        requireId(shipperId, "Shipper ID");

        ShipperWallet wallet = new ShipperWallet();
        wallet.shipperId = shipperId;
        wallet.earningsAvailableBalance = 0L;
        wallet.earningsHeldBalance = 0L;
        wallet.operatingAvailableBalance = 0L;
        wallet.operatingHeldBalance = 0L;
        wallet.currency = BaseConstant.VND_CURRENCY;
        return wallet;
    }

    public void creditAvailable(
            WalletAccountType accountType,
            Long amount,
            String currency
    ) {
        requireAccountType(accountType);
        requireAmount(amount);
        requireCurrency(currency);

        if (accountType == WalletAccountType.EARNINGS) {
            earningsAvailableBalance = Math.addExact(
                    earningsAvailableBalance,
                    amount
            );
        } else {
            operatingAvailableBalance = Math.addExact(
                    operatingAvailableBalance,
                    amount
            );
        }
    }

    public void debitAvailable(
            WalletAccountType accountType,
            Long amount,
            String currency
    ) {
        requireAccountType(accountType);
        requireAmount(amount);
        requireCurrency(currency);
        requireAvailable(accountType, amount);

        if (accountType == WalletAccountType.EARNINGS) {
            earningsAvailableBalance -= amount;
        } else {
            operatingAvailableBalance -= amount;
        }
    }

    public void hold(
            WalletAccountType accountType,
            Long amount,
            String currency
    ) {
        requireAccountType(accountType);
        requireAmount(amount);
        requireCurrency(currency);
        requireAvailable(accountType, amount);

        if (accountType == WalletAccountType.EARNINGS) {
            earningsAvailableBalance -= amount;
            earningsHeldBalance = Math.addExact(
                    earningsHeldBalance,
                    amount
            );
        } else {
            operatingAvailableBalance -= amount;
            operatingHeldBalance = Math.addExact(
                    operatingHeldBalance,
                    amount
            );
        }
    }

    public void releaseHeld(
            WalletAccountType accountType,
            Long amount,
            String currency
    ) {
        requireAccountType(accountType);
        requireAmount(amount);
        requireCurrency(currency);
        requireHeld(accountType, amount);

        if (accountType == WalletAccountType.EARNINGS) {
            earningsHeldBalance -= amount;
            earningsAvailableBalance = Math.addExact(
                    earningsAvailableBalance,
                    amount
            );
        } else {
            operatingHeldBalance -= amount;
            operatingAvailableBalance = Math.addExact(
                    operatingAvailableBalance,
                    amount
            );
        }
    }

    public void captureHeld(
            WalletAccountType accountType,
            Long amount,
            String currency
    ) {
        requireAccountType(accountType);
        requireAmount(amount);
        requireCurrency(currency);
        requireHeld(accountType, amount);

        if (accountType == WalletAccountType.EARNINGS) {
            earningsHeldBalance -= amount;
        } else {
            operatingHeldBalance -= amount;
        }
    }

    public boolean hasAvailableBalance(
            WalletAccountType accountType,
            Long amount
    ) {
        return amount != null
                && amount > 0
                && getAvailableBalance(accountType) >= amount;
    }

    public boolean hasHeldBalance(
            WalletAccountType accountType,
            Long amount
    ) {
        return amount != null
                && amount > 0
                && getHeldBalance(accountType) >= amount;
    }

    public long getAvailableBalance(
            WalletAccountType accountType
    ) {
        requireAccountType(accountType);
        return accountType == WalletAccountType.EARNINGS
                ? earningsAvailableBalance
                : operatingAvailableBalance;
    }

    public long getHeldBalance(WalletAccountType accountType) {
        requireAccountType(accountType);
        return accountType == WalletAccountType.EARNINGS
                ? earningsHeldBalance
                : operatingHeldBalance;
    }

    private void requireAvailable(
            WalletAccountType accountType,
            Long amount
    ) {
        if (getAvailableBalance(accountType) < amount) {
            throw new IllegalStateException(
                    "Shipper wallet available balance is insufficient"
            );
        }
    }

    private void requireHeld(
            WalletAccountType accountType,
            Long amount
    ) {
        if (getHeldBalance(accountType) < amount) {
            throw new IllegalStateException(
                    "Shipper wallet held balance is insufficient"
            );
        }
    }

    private static void requireAccountType(
            WalletAccountType accountType
    ) {
        if (accountType == null) {
            throw new IllegalArgumentException(
                    "Wallet account type is required"
            );
        }
    }

    private void requireCurrency(String currency) {
        if (!this.currency.equals(currency)) {
            throw new IllegalArgumentException(
                    "Wallet operation currency does not match wallet currency"
            );
        }
    }

    private static void requireAmount(Long amount) {
        if (amount == null || amount <= 0) {
            throw new IllegalArgumentException(
                    "Wallet operation amount must be greater than zero"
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
