package com.project.delivery.auth.api.exception;

public class IdentityAccountNotFoundException extends RuntimeException {

    public IdentityAccountNotFoundException(Throwable cause) {
        super("Identity account was not found", cause);
    }
}
