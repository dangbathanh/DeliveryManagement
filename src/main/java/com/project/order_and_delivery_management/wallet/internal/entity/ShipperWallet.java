package com.project.order_and_delivery_management.wallet.internal.entity;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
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

    @Column(name = "available_balance", nullable = false)
    private Long availableBalance;

    @Column(name = "held_balance", nullable = false)
    private Long heldBalance;

    @Column(nullable = false, length = 3)
    private String currency;

    public static ShipperWallet create(Long shipperId) {
        requireId(shipperId, "Shipper ID");

        ShipperWallet wallet = new ShipperWallet();
        wallet.shipperId = shipperId;
        wallet.availableBalance = 0L;
        wallet.heldBalance = 0L;
        wallet.currency = BaseConstant.VND_CURRENCY;
        return wallet;
    }

    public void creditAvailable(Long amount, String currency) {
        requireAmount(amount);
        requireCurrency(currency);
        availableBalance = Math.addExact(availableBalance, amount);
    }

    public void debitAvailable(Long amount, String currency) {
        requireAmount(amount);
        requireCurrency(currency);
        requireAvailable(amount);
        availableBalance -= amount;
    }

    public void hold(Long amount, String currency) {
        requireAmount(amount);
        requireCurrency(currency);
        requireAvailable(amount);

        availableBalance -= amount;
        heldBalance = Math.addExact(heldBalance, amount);
    }

    public void releaseHeld(Long amount, String currency) {
        requireAmount(amount);
        requireCurrency(currency);
        requireHeld(amount);

        heldBalance -= amount;
        availableBalance = Math.addExact(availableBalance, amount);
    }

    public void captureHeld(Long amount, String currency) {
        requireAmount(amount);
        requireCurrency(currency);
        requireHeld(amount);
        heldBalance -= amount;
    }

    public boolean hasAvailableBalance(Long amount) {
        return amount != null
                && amount > 0
                && availableBalance >= amount;
    }

    public boolean hasHeldBalance(Long amount) {
        return amount != null
                && amount > 0
                && heldBalance >= amount;
    }

    private void requireAvailable(Long amount) {
        if (availableBalance < amount) {
            throw new IllegalStateException(
                    "Shipper wallet available balance is insufficient"
            );
        }
    }

    private void requireHeld(Long amount) {
        if (heldBalance < amount) {
            throw new IllegalStateException(
                    "Shipper wallet held balance is insufficient"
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