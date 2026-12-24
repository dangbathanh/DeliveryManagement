package com.project.delivery.core.exception;

import lombok.Getter;
import org.springframework.web.client.RestClientResponseException;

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

    public static IdentityProviderException fromResponse(
            String message,
            RestClientResponseException response,
            boolean unavailable
    ) {
        return new IdentityProviderException(
                message + " status=" + response.getStatusCode().value(),
                null,
                unavailable
        );
    }
}
