package com.project.order_and_delivery_management.payout.internal.entity;

import com.project.order_and_delivery_management.core.entity.BaseEntity;
import com.project.order_and_delivery_management.payout.internal.model.EncryptedPayoutValue;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.SQLRestriction;

@Entity
@Table(name = "customer_refund_accounts")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@SQLRestriction("is_deleted = false")
public class CustomerRefundAccount extends BaseEntity {

    @Column(
            name = "customer_id",
            nullable = false,
            unique = true
    )
    private Long customerId;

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

    public static CustomerRefundAccount create(
            Long customerId,
            String bankBin,
            EncryptedPayoutValue encryptedAccountNumber,
            String maskedAccountNumber
    ) {
        requireCustomerId(customerId);

        CustomerRefundAccount account =
                new CustomerRefundAccount();

        account.customerId = customerId;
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

        providerAccountName = null;
        active = true;
    }

    public void deactivate() {
        if (!active) {
            throw new IllegalStateException(
                    "Customer refund account is already inactive"
            );
        }

        active = false;
    }

    public void recordProviderAccountName(
            String providerAccountName
    ) {
        requireText(
                providerAccountName,
                "Provider account name"
        );

        this.providerAccountName = providerAccountName;
    }

    private static void requireCustomerId(Long customerId) {
        if (customerId == null || customerId <= 0) {
            throw new IllegalArgumentException(
                    "Customer ID must be greater than zero"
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
            String fieldName
    ) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " is required"
            );
        }
    }
}