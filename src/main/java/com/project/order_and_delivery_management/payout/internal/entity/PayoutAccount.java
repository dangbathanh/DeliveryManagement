package com.project.order_and_delivery_management.payout.internal.entity;

import com.project.order_and_delivery_management.core.entity.BaseEntity;
import com.project.order_and_delivery_management.payout.internal.model.EncryptedPayoutValue;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "payout_accounts")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PayoutAccount extends BaseEntity {

    @Column(
            name = "shipper_id",
            nullable = false,
            unique = true
    )
    private Long shipperId;

    @Column(
            name = "bank_bin",
            nullable = false,
            length = 20
    )
    private String bankBin;

    @Column(
            name = "account_number_ciphertext",
            nullable = false,
            length = 1_024
    )
    private String accountNumberCiphertext;

    @Column(
            name = "account_number_key_id",
            nullable = false,
            length = 50
    )
    private String accountNumberKeyId;

    @Column(
            name = "masked_account_number",
            nullable = false,
            length = 32
    )
    private String maskedAccountNumber;

    @Column(
            name = "provider_account_name",
            length = 255
    )
    private String providerAccountName;

    @Column(nullable = false)
    private boolean active;

    public static PayoutAccount create(
            Long shipperId,
            String bankBin,
            EncryptedPayoutValue encryptedAccountNumber,
            String maskedAccountNumber
    ) {
        requireShipperId(shipperId);

        PayoutAccount account = new PayoutAccount();
        account.shipperId = shipperId;

        account.replace(
                bankBin,
                encryptedAccountNumber,
                maskedAccountNumber
        );

        return account;
    }

    public void replace(
            String bankBin,
            EncryptedPayoutValue encryptedAccountNumber,
            String maskedAccountNumber
    ) {
        requireText(bankBin, "Bank BIN");
        requireEncryptedValue(encryptedAccountNumber);
        requireText(
                maskedAccountNumber,
                "Masked account number"
        );

        this.bankBin = bankBin;
        this.accountNumberCiphertext =
                encryptedAccountNumber.ciphertext();
        this.accountNumberKeyId =
                encryptedAccountNumber.keyId();
        this.maskedAccountNumber = maskedAccountNumber;

        /*
         * Tài khoản mới chưa có tên được provider xác nhận.
         */
        this.providerAccountName = null;
        this.active = true;
    }

    public void deactivate() {
        if (!active) {
            throw new IllegalStateException(
                    "Payout account is already inactive"
            );
        }

        active = false;
    }

    public void recordProviderAccountName(String accountName) {
        requireText(accountName, "Provider account name");
        providerAccountName = accountName;
    }

    private static void requireShipperId(Long shipperId) {
        if (shipperId == null || shipperId <= 0) {
            throw new IllegalArgumentException(
                    "Shipper ID must be greater than zero"
            );
        }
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
}