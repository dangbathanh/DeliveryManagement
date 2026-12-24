package com.project.delivery.core.exception;

import lombok.Getter;

@Getter
public class IdentityProviderException extends RuntimeException {

    private final boolean unavailable;

    public IdentityProviderException(
            String message,
            Throwable cause,
            boolean unavailable
    ) {
        super(message, cause);
        this.unavailable = unavailable;
    }
}
