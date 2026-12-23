package com.project.delivery.customer.internal.constant;

public final class CustomerRegistrationErrorCode {

    public static final String SESSION_EXPIRED =
            "error.register.session.expired";
    public static final String OTP_INVALID =
            "error.otp.invalid";
    public static final String OTP_EXPIRED =
            "error.otp.expired";
    public static final String OTP_BLOCKED =
            "error.otp.blocked";
    public static final String OTP_RESEND_NOT_AVAILABLE =
            "error.otp.resend.not.available";
    public static final String OTP_RESEND_EXCEEDED =
            "error.otp.resend.exceeded";
    public static final String VERIFICATION_IN_PROGRESS =
            "error.register.verification.in.progress";
    public static final String EMAIL_EXISTS =
            "error.customer.email.exists";
    public static final String PHONE_NUMBER_EXISTS =
            "error.customer.phone.exists";
    public static final String USERNAME_EXISTS =
            "error.user.username.exists";

    public static final String ACCOUNT_DATA_REJECTED =
            "error.register.account.data.rejected";

    private CustomerRegistrationErrorCode() {
    }
}
