package com.project.delivery.auth.api.exception;

public class IdentityAccountNotFoundException extends RuntimeException {

    public IdentityAccountNotFoundException() {
        super("Identity account was not found");
    }
}
