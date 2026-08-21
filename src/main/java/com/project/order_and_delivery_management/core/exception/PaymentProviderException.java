package com.project.order_and_delivery_management.core.exception;

import lombok.Getter;

@Getter
public class PaymentProviderException extends RuntimeException {

    private final boolean outcomeUncertain;

    public PaymentProviderException(String message) {
        this(message, null, true);
    }

    public PaymentProviderException(
            String message,
            Throwable cause
    ) {
        this(message, cause, true);
    }

    public PaymentProviderException(
            String message,
            boolean outcomeUncertain
    ) {
        this(message, null, outcomeUncertain);
    }

    public PaymentProviderException(
            String message,
            Throwable cause,
            boolean outcomeUncertain
    ) {
        super(message, cause);
        this.outcomeUncertain = outcomeUncertain;
    }

}