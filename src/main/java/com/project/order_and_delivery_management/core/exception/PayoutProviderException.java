package com.project.order_and_delivery_management.core.exception;

import lombok.Getter;

@Getter
public class PayoutProviderException extends RuntimeException {

    private final boolean outcomeUncertain;

    public PayoutProviderException(
            String message,
            boolean outcomeUncertain
    ) {
        this(message, null, outcomeUncertain);
    }

    public PayoutProviderException(
            String message,
            Throwable cause,
            boolean outcomeUncertain
    ) {
        super(message, cause);
        this.outcomeUncertain = outcomeUncertain;
    }
}