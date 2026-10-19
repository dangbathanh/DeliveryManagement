package com.project.order_and_delivery_management.payout.internal.model;

import lombok.Getter;

@Getter
public final class PayosPayoutSubmission {

    private final Long sourceId;
    private final String providerReference;
    private final String idempotencyKey;
    private final Long amount;
    private final String description;
    private final String bankBin;
    private final String accountNumber;

    /*
     * Constructor giữ tương thích với Withdrawal hiện tại.
     */
    public PayosPayoutSubmission(
            Long withdrawalId,
            String providerReference,
            Long amount,
            String bankBin,
            String accountNumber
    ) {
        this(
                withdrawalId,
                providerReference,
                providerReference,
                amount,
                "Rut tien shipper " + withdrawalId,
                bankBin,
                accountNumber
        );
    }

    public PayosPayoutSubmission(
            Long sourceId,
            String providerReference,
            String idempotencyKey,
            Long amount,
            String description,
            String bankBin,
            String accountNumber
    ) {
        this.sourceId = sourceId;
        this.providerReference = providerReference;
        this.idempotencyKey = idempotencyKey;
        this.amount = amount;
        this.description = description;
        this.bankBin = bankBin;
        this.accountNumber = accountNumber;
    }

    @Override
    public String toString() {
        return "PayosPayoutSubmission["
                + "sourceId=" + sourceId
                + ", providerReference="
                + providerReference
                + ", amount=" + amount
                + ", description=" + description
                + ", bankBin=" + bankBin
                + ", accountNumber=REDACTED]";
    }
}