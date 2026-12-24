package com.project.delivery.shipper.internal.constant;

public final class ShipperRegistrationErrorCode {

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

    public static final String SHIPPER_EMAIL_EXISTS =
            "error.shipper.email.exists";

    public static final String SHIPPER_PHONE_EXISTS =
            "error.shipper.phone.exists";

    public static final String ACCOUNT_DATA_REJECTED =
            "error.register.account.data.rejected";

    private ShipperRegistrationErrorCode() {
    }
}
