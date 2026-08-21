package com.project.order_and_delivery_management.core.exception;

public class RoutingProviderException extends RuntimeException {

    public RoutingProviderException(String message) {
        super(message);
    }

    public RoutingProviderException(String message, Throwable cause) {
        super(message, cause);
    }
}