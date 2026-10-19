package com.project.order_and_delivery_management.payout.internal.dto.request;

public final class PayosCreatePayoutRequest {

    private final String referenceId;
    private final Long amount;
    private final String description;
    private final String toBin;
    private final String toAccountNumber;

    public PayosCreatePayoutRequest(
            String referenceId,
            Long amount,
            String description,
            String toBin,
            String toAccountNumber
    ) {
        this.referenceId = referenceId;
        this.amount = amount;
        this.description = description;
        this.toBin = toBin;
        this.toAccountNumber = toAccountNumber;
    }

    public String getReferenceId() {
        return referenceId;
    }

    public Long getAmount() {
        return amount;
    }

    public String getDescription() {
        return description;
    }

    public String getToBin() {
        return toBin;
    }

    public String getToAccountNumber() {
        return toAccountNumber;
    }

    @Override
    public String toString() {
        return "PayosCreatePayoutRequest["
                + "referenceId=" + referenceId
                + ", amount=" + amount
                + ", description=" + description
                + ", toBin=" + toBin
                + ", toAccountNumber=REDACTED]";
    }
}