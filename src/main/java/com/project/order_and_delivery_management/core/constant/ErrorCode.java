package com.project.order_and_delivery_management.core.constant;

public class ErrorCode {

    public static final String COD_RETURN_NOT_ALLOWED =
            "error.cod.return.not.allowed";
    public static final String COD_RETURN_RECEIVER_ALREADY_COLLECTED =
            "error.cod.return.receiver.already.collected";
    public static final String ORDER_RETURN_PRICING_MISSING =
            "error.order.return.pricing.missing";

    public static final String ORDER_PRICING_PREVIEW_CHANGED =
            "error.order.pricing.preview.changed";


    private ErrorCode() {
    }

    public static final String VALIDATE_ERROR = "error.validation";
    public static final String SYSTEM_ERROR = "error.system";
    public static final String ACCESS_DENIED = "error.access.denied";
    public static final String CONSTRAINT_ERROR = "error.constrain";
    public static final String BAD_CREDENTIALS = "error.bad.credentials";
    public static final String FILE_SIZE_EXCEED = "error.file.size.exceed";

    public static final String TOKEN_INVALID = "error.auth.token.invalid";
    public static final String TOKEN_EXPIRED = "error.auth.token.expired";

    public static final String ENCRYPTION_ERROR = "error.encrypt";
    public static final String DECRYPTION_ERROR = "error.decrypt";

    public static final String USER_NOT_FOUND = "error.user.not.found";
    public static final String USER_USERNAME_EXISTS = "error.user.username.exists";

    public static final String MALFORMED_JSON = "MALFORMED_JSON";

    public static final String REFRESH_TOKEN_REUSED =
            "error.auth.refresh.token.reused";

    public static final String AUTH_SESSION_NOT_FOUND =
            "error.auth.session.not.found";

    public static final String ACCOUNT_INACTIVE =
            "error.auth.account.inactive";

    public static final String PASSWORD_RESET_SESSION_INVALID =
            "error.auth.password.reset.session.invalid";

    public static final String PASSWORD_RESET_OTP_INVALID =
            "error.auth.password.reset.otp.invalid";

    public static final String PASSWORD_RESET_OTP_EXPIRED =
            "error.auth.password.reset.otp.expired";

    public static final String PASSWORD_RESET_OTP_BLOCKED =
            "error.auth.password.reset.otp.blocked";

    public static final String PASSWORD_RESET_TOKEN_INVALID =
            "error.auth.password.reset.token.invalid";

    public static final String PASSWORD_CONFIRMATION_MISMATCH =
            "error.auth.password.confirmation.mismatch";

    public static final String CUSTOMER_NOT_FOUND =
            "error.customer.not.found";

    public static final String SHIPPER_NOT_FOUND =
            "error.shipper.not.found";

    public static final String ACCOUNT_SUSPENDED =
            "error.auth.account.suspended";

    public static final String ACCOUNT_BANNED =
            "error.auth.account.banned";

    public static final String ACCOUNT_STATUS_TRANSITION_INVALID =
            "error.account.status.transition.invalid";

    public static final String ACCOUNT_SUSPENSION_UNTIL_INVALID =
            "error.account.suspension.until.invalid";

    public static final String ACCOUNT_RESTRICTION_NOT_SUPPORTED =
            "error.account.restriction.not.supported";

    public static final String ADDRESS_NOT_FOUND =
            "error.customer.address.not.found";

    public static final String CUSTOMER_ADDRESS_LIMIT_REACHED =
            "error.customer.address.limit.reached";

    public static final String SHIPPER_ONBOARDING_STATUS_INVALID =
            "error.shipper.onboarding.status.invalid";

    public static final String SHIPPER_REGISTRATION_PENDING_EXISTS =
            "error.shipper.registration.pending.exists";

    public static final String SHIPPER_PROFILE_IMAGE_REQUIRED =
            "error.shipper.profile.image.required";

    public static final String SHIPPER_PROFILE_IMAGE_SIZE_EXCEEDED =
            "error.shipper.profile.image.size.exceeded";

    public static final String SHIPPER_PROFILE_IMAGE_FORMAT_UNSUPPORTED =
            "error.shipper.profile.image.format.unsupported";

    public static final String SHIPPER_PROFILE_IMAGE_INVALID =
            "error.shipper.profile.image.invalid";
    public static final String SHIPPER_REGISTRATION_NOT_FOUND =
            "error.shipper.registration.not.found";
    public static final String SHIPPER_REGISTRATION_STATUS_INVALID =
            "error.shipper.registration.status.invalid";
    public static final String SHIPPER_ONLINE_STATUS_NOT_ALLOWED =
            "error.shipper.online.status.not.allowed";

    public static final String ROUTE_REQUEST_INVALID =
            "error.routing.request.invalid";
    public static final String ROUTE_NOT_FOUND =
            "error.routing.route.not.found";

    public static final String ROUTING_PROVIDER_UNAVAILABLE =
            "error.routing.provider.unavailable";

    public static final String SHIPPER_LOCATION_UPDATE_NOT_ALLOWED =
            "error.shipper.location.update.not.allowed";

    public static final String SHIPPER_LOCATION_SEARCH_INVALID =
            "error.shipper.location.search.invalid";

    public static final String SHIPPING_RATE_CARD_NOT_FOUND =
            "error.pricing.rate.card.not.found";

    public static final String SHIPPING_RATE_CARD_NOT_EDITABLE =
            "error.pricing.rate.card.not.editable";

    public static final String SHIPPING_RATE_CARD_STATUS_INVALID =
            "error.pricing.rate.card.status.invalid";

    public static final String SHIPPING_RATE_CARD_CONFIGURATION_INVALID =
            "error.pricing.rate.card.configuration.invalid";

    public static final String SHIPPING_RATE_CARD_VERSION_CONFLICT =
            "error.pricing.rate.card.version.conflict";

    public static final String SHIPPING_PRICING_REQUEST_INVALID =
            "error.pricing.request.invalid";

    public static final String SHIPPING_PRICING_NOT_CONFIGURED =
            "error.pricing.not.configured";

    public static final String VOUCHER_NOT_FOUND =
            "error.voucher.not.found";

    public static final String VOUCHER_CODE_EXISTS =
            "error.voucher.code.exists";

    public static final String VOUCHER_NOT_EDITABLE =
            "error.voucher.not.editable";

    public static final String VOUCHER_STATUS_INVALID =
            "error.voucher.status.invalid";

    public static final String VOUCHER_CONFIGURATION_INVALID =
            "error.voucher.configuration.invalid";

    public static final String VOUCHER_VERSION_CONFLICT =
            "error.voucher.version.conflict";

    public static final String VOUCHER_NOT_AVAILABLE =
            "error.voucher.not.available";

    public static final String VOUCHER_MINIMUM_GROSS_FEE_NOT_MET =
            "error.voucher.minimum.gross.fee.not.met";

    public static final String VOUCHER_TOTAL_USAGE_LIMIT_REACHED =
            "error.voucher.total.usage.limit.reached";

    public static final String VOUCHER_CUSTOMER_USAGE_LIMIT_REACHED =
            "error.voucher.customer.usage.limit.reached";

    public static final String VOUCHER_ORDER_ALREADY_REDEEMED =
            "error.voucher.order.already.redeemed";

    public static final String ORDER_NOT_FOUND =
            "error.order.not.found";

    public static final String RECEIVER_ACCOUNT_REQUIRED_FOR_ONLINE_PAYMENT =
            "error.order.receiver.account.required.for.online.payment";

    public static final String ORDER_CANCELLATION_NOT_ALLOWED =
            "error.order.cancellation.not.allowed";

    public static final String ORDER_ONLINE_PAYMENT_AMOUNT_OUT_OF_RANGE =
            "error.order.online.payment.amount.out.of.range";

    public static final String ORDER_ONLINE_PAYMENT_NOT_ALLOWED =
            "error.order.online.payment.not.allowed";

    public static final String ORDER_PAYMENT_WINDOW_EXPIRED =
            "error.order.payment.window.expired";

    public static final String PAYMENT_IDEMPOTENCY_KEY_INVALID =
            "error.payment.idempotency.key.invalid";

    public static final String PAYMENT_PAYER_ACCOUNT_NOT_ACTIVE =
            "error.payment.payer.account.not.active";

    public static final String PAYMENT_ALREADY_PAID =
            "error.payment.already.paid";

    public static final String PAYMENT_ATTEMPT_IN_PROGRESS =
            "error.payment.attempt.in.progress";

    public static final String PAYMENT_PROVIDER_UNAVAILABLE =
            "error.payment.provider.unavailable";

    public static final String PAYMENT_WEBHOOK_INVALID =
            "error.payment.webhook.invalid";

    public static final String ORDER_COD_AMOUNT_OUT_OF_RANGE =
            "error.order.cod.amount.out.of.range";

    public static final String ORDER_GOODS_COLLECTION_AMOUNT_OUT_OF_RANGE =
            "error.order.goods.collection.amount.out.of.range";

    public static final String ORDER_ASSIGNMENT_NOT_ALLOWED =
            "error.order.assignment.not.allowed";

    public static final String ORDER_SHIPPING_FEE_PAYMENT_SELECTION_INVALID =
            "error.order.shipping.fee.payment.selection.invalid";

    public static final String DELIVERY_OFFER_NOT_FOUND =
            "error.assignment.offer.not.found";

    public static final String DELIVERY_OFFER_NOT_PENDING =
            "error.assignment.offer.not.pending";

    public static final String DELIVERY_OFFER_EXPIRED =
            "error.assignment.offer.expired";

    public static final String DELIVERY_OFFER_ACCEPT_NOT_ALLOWED =
            "error.assignment.offer.accept.not.allowed";

    public static final String SHIPPER_ACTIVE_ASSIGNMENT_EXISTS =
            "error.assignment.shipper.active.exists";

    public static final String DELIVERY_ASSIGNMENT_NOT_FOUND =
            "error.assignment.current.not.found";

    public static final String ORDER_MATCHING_NOT_FOUND =
            "error.assignment.matching.not.found";

    public static final String ORDER_MATCHING_RETRY_NOT_ALLOWED =
            "error.assignment.matching.retry.not.allowed";

    public static final String DELIVERY_ASSIGNMENT_CANCEL_NOT_ALLOWED =
            "error.assignment.cancel.not.allowed";

    public static final String NOTIFICATION_DEVICE_NOT_FOUND =
            "error.notification.device.not.found";

    public static final String DELIVERY_PROOF_IMAGE_COUNT_INVALID =
            "error.delivery.proof.image.count.invalid";

    public static final String DELIVERY_PROOF_IMAGE_REQUIRED =
            "error.delivery.proof.image.required";

    public static final String DELIVERY_PROOF_IMAGE_SIZE_EXCEEDED =
            "error.delivery.proof.image.size.exceeded";

    public static final String DELIVERY_PROOF_IMAGE_FORMAT_UNSUPPORTED =
            "error.delivery.proof.image.format.unsupported";

    public static final String DELIVERY_PROOF_IMAGE_INVALID =
            "error.delivery.proof.image.invalid";

    public static final String DELIVERY_PROOF_ALREADY_EXISTS =
            "error.delivery.proof.already.exists";

    public static final String ORDER_PICKUP_NOT_ALLOWED =
            "error.order.pickup.not.allowed";

    public static final String DELIVERY_PICKUP_NOT_ALLOWED =
            "error.assignment.pickup.not.allowed";

    public static final String DELIVERY_RECEIVER_COLLECTION_NOT_ALLOWED =
            "error.assignment.receiver.collection.not.allowed";

    public static final String ORDER_DELIVERY_START_NOT_ALLOWED =
            "error.order.delivery.start.not.allowed";

    public static final String ORDER_DELIVERY_COMPLETION_NOT_ALLOWED =
            "error.order.delivery.completion.not.allowed";

    public static final String DELIVERY_START_NOT_ALLOWED =
            "error.assignment.delivery.start.not.allowed";

    public static final String DELIVERY_COMPLETION_NOT_ALLOWED =
            "error.assignment.delivery.completion.not.allowed";

    public static final String DELIVERY_CASH_COLLECTION_INCOMPLETE =
            "error.assignment.delivery.cash.collection.incomplete";

    public static final String DELIVERY_ACTION_NOT_ALLOWED =
            "error.delivery.action.not.allowed";

    public static final String ORDER_RETURN_NOT_ALLOWED =
            "error.order.return.not.allowed";

    public static final String ORDER_RETURN_COMPLETION_NOT_ALLOWED =
            "error.order.return.completion.not.allowed";

    public static final String DELIVERY_FAILURE_REPLAY_MISMATCH =
            "error.delivery.failure.replay.mismatch";

    public static final String ORDER_DELIVERY_VERIFICATION_NOT_ALLOWED =
            "error.order.delivery.verification.not.allowed";

    public static final String ORDER_RETURN_VERIFICATION_NOT_ALLOWED =
            "error.order.return.verification.not.allowed";

    public static final String MANUAL_ASSIGNMENT_NOT_ALLOWED =
            "error.assignment.manual.not.allowed";

    public static final String MANUAL_ASSIGNMENT_SHIPPER_UNAVAILABLE =
            "error.assignment.manual.shipper.unavailable";

    public static final String SHIPPER_WALLET_OPERATION_INVALID =
            "error.shipper.wallet.operation.invalid";

    public static final String SHIPPER_WALLET_OPERATION_REPLAY_MISMATCH =
            "error.shipper.wallet.operation.replay.mismatch";

    public static final String SHIPPER_WALLET_AVAILABLE_BALANCE_INSUFFICIENT =
            "error.shipper.wallet.available.balance.insufficient";

    public static final String SHIPPER_WALLET_HELD_BALANCE_INSUFFICIENT =
            "error.shipper.wallet.held.balance.insufficient";

    public static final String SHIPPER_WALLET_TOP_UP_AMOUNT_OUT_OF_RANGE =
            "SHIPPER_WALLET_TOP_UP_AMOUNT_OUT_OF_RANGE";

    public static final String SHIPPER_WALLET_TOP_UP_ACCOUNT_NOT_ACTIVE =
            "SHIPPER_WALLET_TOP_UP_ACCOUNT_NOT_ACTIVE";

    public static final String SHIPPER_WALLET_TOP_UP_IDEMPOTENCY_KEY_INVALID =
            "SHIPPER_WALLET_TOP_UP_IDEMPOTENCY_KEY_INVALID";

    public static final String SHIPPER_WALLET_TOP_UP_REPLAY_MISMATCH =
            "SHIPPER_WALLET_TOP_UP_REPLAY_MISMATCH";

    public static final String SHIPPER_WALLET_TOP_UP_NOT_FOUND =
            "SHIPPER_WALLET_TOP_UP_NOT_FOUND";

    public static final String SHIPPER_RATING_NOT_ALLOWED =
            "error.shipper.rating.not.allowed";

    public static final String SHIPPER_RATING_REPLAY_MISMATCH =
            "error.shipper.rating.replay.mismatch";

    public static final String SHIPPER_RATING_NOT_FOUND =
            "error.shipper.rating.not.found";

    public static final String PAYOUT_ACCOUNT_NOT_FOUND =
            "error.payout.account.not.found";

    public static final String PAYOUT_ACCOUNT_SHIPPER_NOT_ACTIVE =
            "error.payout.account.shipper.not.active";

    public static final String WITHDRAWAL_AMOUNT_OUT_OF_RANGE =
            "error.withdrawal.amount.out.of.range";

    public static final String WITHDRAWAL_IDEMPOTENCY_KEY_INVALID =
            "error.withdrawal.idempotency.key.invalid";

    public static final String WITHDRAWAL_REPLAY_MISMATCH =
            "error.withdrawal.replay.mismatch";

    public static final String WITHDRAWAL_IN_PROGRESS =
            "error.withdrawal.in.progress";

    public static final String WITHDRAWAL_PAYOUT_ACCOUNT_REQUIRED =
            "error.withdrawal.payout.account.required";

    public static final String WITHDRAWAL_SHIPPER_NOT_ACTIVE =
            "error.withdrawal.shipper.not.active";

    public static final String WITHDRAWAL_DAILY_COUNT_LIMIT_REACHED =
            "error.withdrawal.daily.count.limit.reached";

    public static final String WITHDRAWAL_DAILY_AMOUNT_LIMIT_REACHED =
            "error.withdrawal.daily.amount.limit.reached";

    public static final String WITHDRAWAL_NOT_FOUND =
            "error.withdrawal.not.found";

    public static final String DELIVERY_TRACKING_NOT_AVAILABLE =
            "error.delivery.tracking.not.available";

    public static final String DELIVERY_TRACKING_LOCATION_INVALID =
            "error.delivery.tracking.location.invalid";

    public static final String CUSTOMER_REFUND_ACCOUNT_NOT_FOUND =
            "error.refund.account.not.found";

    public static final String
            CUSTOMER_REFUND_ACCOUNT_CUSTOMER_NOT_ACTIVE =
            "error.refund.account.customer.not.active";

    public static final String REFUND_ACCOUNT_REQUIRED =
            "error.refund.account.required";

    public static final String REFUND_NOT_FOUND =
            "error.refund.not.found";

    public static final String REFUND_MANUAL_REVIEW_REQUIRED =
            "error.refund.manual.review.required";

}
