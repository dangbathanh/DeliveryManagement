package com.project.order_and_delivery_management.core.exception;

import lombok.Getter;

@Getter
public class RefundProviderException
        extends RuntimeException {

    private final boolean outcomeUncertain;

    public RefundProviderException(
            String message,
            boolean outcomeUncertain
    ) {
        this(message, null, outcomeUncertain);
    }

    public RefundProviderException(
            String message,
            Throwable cause,
            boolean outcomeUncertain
    ) {
        super(message, cause);
        this.outcomeUncertain = outcomeUncertain;
    }
}