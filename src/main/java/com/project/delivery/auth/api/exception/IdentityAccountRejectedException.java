package com.project.delivery.auth.api.exception;

public class IdentityAccountRejectedException extends RuntimeException {

    public IdentityAccountRejectedException(Throwable cause) {
        super("Identity account data was rejected", cause);
    }
}
