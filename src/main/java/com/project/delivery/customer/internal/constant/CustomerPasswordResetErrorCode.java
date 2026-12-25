package com.project.delivery.customer.internal.constant;

public final class CustomerPasswordResetErrorCode {

    public static final String SESSION_INVALID =
            "error.auth.password.reset.session.invalid";
    public static final String OTP_INVALID =
            "error.auth.password.reset.otp.invalid";
    public static final String OTP_EXPIRED =
            "error.auth.password.reset.otp.expired";
    public static final String OTP_BLOCKED =
            "error.auth.password.reset.otp.blocked";
    public static final String TOKEN_INVALID =
            "error.auth.password.reset.token.invalid";
    public static final String PASSWORD_CONFIRMATION_MISMATCH =
            "error.auth.password.confirmation.mismatch";

    private CustomerPasswordResetErrorCode() {
    }
}
