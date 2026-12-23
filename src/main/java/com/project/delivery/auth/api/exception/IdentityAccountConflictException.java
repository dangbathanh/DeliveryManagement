package com.project.delivery.auth.api.exception;

import com.project.delivery.auth.api.model.IdentityAccountConflictReason;
import lombok.Getter;

@Getter
public class IdentityAccountConflictException extends RuntimeException {

    private final IdentityAccountConflictReason reason;

    public IdentityAccountConflictException(IdentityAccountConflictReason reason) {
        super("Identity account already exists. reason=" + reason);
        this.reason = reason;
    }
}
