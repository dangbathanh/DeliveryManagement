package com.project.delivery.core.constant;

import java.math.BigDecimal;
import java.time.Duration;

public class BaseConstant {

    public static final int RETURN_FEE_RATE_PERCENT = 50;
    public static final int PERCENT_DENOMINATOR = 100;

    private BaseConstant() {
    }

    public static final String COMMON_SUCCESS_CODE = "2001";
    public static final String COMMON_SUCCESS_MSG = "Success";
    public static final String DEFAULT_TIMEZONE = "Asia/Ho_Chi_Minh";
    public static final String DEFAULT_LOCALE = "vi";

    public static final String JWT_TYPE = "Bearer";
    public static final String AUTHENTICATION_ENTRY_POINT_MSG_ATTR = "errorMsg";
    public static final String CORRELATION_ID_HEADER = "x-correlation-id";


    // Date format
    public static final String ISO_8601 = "yyyy-MM-dd'T'HH:mm:ssZ";
    public static final String DD_MM_YYYY = "dd/MM/yyyy";
    public static final String DD_MM_YYYY_HH_MM_SS = "dd/MM/yyyy HH:mm:ss";

    // Special character
    public static final String UNDERSCORE = "_";
    public static final String DASH = "-";
    public static final String DOT = ".";
    public static final String COMMA = ",";
    public static final String SEMICOLON = ";";
    public static final String COLON = ":";
    public static final String SPACE = " ";
    public static final String AT = "@";
    public static final String HASH = "#";
    public static final String DOLLAR = "$";
    public static final String PERCENT = "%";
    public static final String CARET = "^";
    public static final String SLASH = "/";
    public static final String BACKSLASH = "\\";
    public static final String PIPE = "|";
    public static final String PLUS = "+";
    public static final String NEW_LINE = "\n";
    public static final String TAB = "\t";

    public static final long MAX_PRESIGNED_EXPIRY_SECONDS = 7 * 24 * 60 * 60;

    public static final Duration REGISTER_OTP_TTL = Duration.ofMinutes(3);
    public static final Duration REGISTER_RESEND_COOLDOWN = Duration.ofMinutes(1);
    public static final Duration REGISTER_SESSION_TTL = Duration.ofMinutes(10);
    public static final int REGISTER_MAX_ATTEMPT = 5;
    public static final int REGISTER_MAX_RESEND = 5;

    public static final Duration PASSWORD_RESET_OTP_TTL = Duration.ofMinutes(5);
    public static final Duration PASSWORD_RESET_RESEND_COOLDOWN = Duration.ofMinutes(1);
    public static final Duration PASSWORD_RESET_SESSION_TTL = Duration.ofMinutes(15);
    public static final Duration PASSWORD_RESET_TOKEN_TTL = Duration.ofMinutes(10);
    public static final int PASSWORD_RESET_MAX_ATTEMPT = 5;
    public static final int PASSWORD_RESET_MAX_RESEND = 5;

    public static final int OTP_BOUND = 1_000_000;
    public static final int PASSWORD_RESET_TOKEN_BYTE_LENGTH = 32;

    public static final int ACCOUNT_RESTRICTION_REASON_MAX_LENGTH = 500;

    public static final int CUSTOMER_ADDRESS_MAX_COUNT = 20;
    public static final int CUSTOMER_ADDRESS_CONTACT_NAME_MAX_LENGTH = 255;
    public static final int CUSTOMER_ADDRESS_CONTACT_PHONE_MAX_LENGTH = 20;
    public static final int CUSTOMER_ADDRESS_DETAIL_MAX_LENGTH = 255;
    public static final int CUSTOMER_ADDRESS_MAP_MAX_LENGTH = 255;

    public static final String COMPUTE_ROUTES_PATH = "/directions/v2:computeRoutes";
    public static final String ROUTE_FIELD_MASK = "routes.distanceMeters,routes.duration";

    public static final BigDecimal MIN_LATITUDE = BigDecimal.valueOf(-90);
    public static final BigDecimal MAX_LATITUDE = BigDecimal.valueOf(90);
    public static final BigDecimal MIN_LONGITUDE = BigDecimal.valueOf(-180);
    public static final BigDecimal MAX_LONGITUDE = BigDecimal.valueOf(180);

    public static final Duration SHIPPER_CANDIDATE_LOCATION_TTL =
            Duration.ofSeconds(30);

    public static final int SHIPPER_LOCATION_SEARCH_OVERSAMPLING_FACTOR = 3;

    public static final int SHIPPER_LOCATION_MAX_RESULT = 50;

    public static final double SHIPPER_LOCATION_MAX_RADIUS_KILOMETERS = 20.0;

    public static final BigDecimal SHIPPER_LOCATION_MAX_ACCURACY_METERS =
            BigDecimal.valueOf(100);

    public static final String CANDIDATE_GEO_KEY =
            "shipper:location:candidate:geo";

    public static final String CANDIDATE_DATA_KEY_PREFIX =
            "shipper:location:candidate:data:";

    public static final String ORDER_CODE_PREFIX = "GHX";
    public static final String ORDER_CODE_DATE_PATTERN = "uuMMdd";
    public static final String ORDER_CODE_ALPHABET =
            "0123456789ABCDEFGHJKMNPQRSTVWXYZ";
    public static final int ORDER_CODE_RANDOM_LENGTH = 6;
    public static final int ORDER_CODE_LENGTH = 16;
    public static final int ORDER_CODE_MAX_ATTEMPTS = 3;
    public static final String ORDER_CODE_UNIQUE_CONSTRAINT =
            "uk_orders_order_code";
    public static final int ORDER_IDEMPOTENCY_KEY_MAX_LENGTH = 100;
    public static final int ORDER_REQUEST_HASH_LENGTH = 64;
    public static final String ORDER_IDEMPOTENCY_UNIQUE_CONSTRAINT =
            "uk_orders_customer_idempotency_key";

    public static final int ORDER_TYPE_MAX_LENGTH = 50;
    public static final int ORDER_DESCRIPTION_MAX_LENGTH = 500;
    public static final int ORDER_CONTACT_NAME_MAX_LENGTH = 255;
    public static final int ORDER_CONTACT_PHONE_MAX_LENGTH = 20;
    public static final String ORDER_CONTACT_PHONE_PATTERN = "0\\d{9,10}";
    public static final int ORDER_DETAIL_ADDRESS_MAX_LENGTH = 255;
    public static final int ORDER_TEXT_MAX_LENGTH = 65_535;

    public static final int SHIPPING_RATE_CARD_NAME_MAX_LENGTH = 100;
    public static final int SHIPPING_RATE_CARD_CODE_MAX_LENGTH = 50;
    public static final int SHIPPING_RATE_CARD_MAX_PAGE_SIZE = 100;

    public static final long SHIPPING_MAX_DISTANCE_METERS = 2_000_000L;
    public static final long SHIPPING_MAX_AMOUNT_VND = 1_000_000_000L;

    public static final String SHIPPING_RATE_CARD_CODE_PREFIX = "SRC-";
    public static final String VND_CURRENCY = "VND";

    public static final long SHIPPING_BILLING_UNIT_METERS = 1_000L;
    public static final int VOUCHER_CODE_MAX_LENGTH = 50;
    public static final int VOUCHER_NAME_MAX_LENGTH = 100;
    public static final int VOUCHER_DESCRIPTION_MAX_LENGTH = 500;
    public static final int VOUCHER_MAX_PAGE_SIZE = 100;
    public static final long VOUCHER_MAX_AMOUNT_VND = 1_000_000_000L;
    public static final long VOUCHER_MAX_TOTAL_USAGE = 10_000_000L;
    public static final int VOUCHER_MAX_PER_CUSTOMER_USAGE = 1_000;
    public static final long VOUCHER_PERCENTAGE_MAX = 100L;

    public static final long ORDER_MAX_DECLARED_GOODS_VALUE_VND =
            1_000_000_000L;
    public static final long ORDER_MAX_GOODS_COLLECTION_AMOUNT_VND =
            1_000_000L;

    public static final int ORDER_MAX_PAGE_SIZE = 100;

    public static final long ONLINE_PAYMENT_MIN_AMOUNT_VND = 1_000L;
    public static final long ONLINE_PAYMENT_MAX_AMOUNT_VND = 50_000_000L;
    public static final Duration ONLINE_PAYMENT_WINDOW = Duration.ofHours(24);

    public static final int PAYMENT_IDEMPOTENCY_KEY_MAX_LENGTH = 100;

    public static final String PAYMENT_MERCHANT_ORDER_ID_PREFIX =
            "PAY";

    public static final int PAYMENT_PROVIDER_MESSAGE_MAX_LENGTH = 255;

    public static final Duration DELIVERY_OFFER_TTL =
            Duration.ofSeconds(20);

    public static final Duration DELIVERY_OFFER_GRACE_PERIOD =
            Duration.ofSeconds(3);

    public static final int ASSIGNMENT_CANCELLATION_REASON_MAX_LENGTH =
            500;

    public static final int ASSIGNMENT_MAX_PAGE_SIZE =
            100;

    public static final int DELIVERY_PROOF_MIN_IMAGE_COUNT = 1;
    public static final int DELIVERY_PROOF_MAX_IMAGE_COUNT = 3;

    public static final long DELIVERY_PROOF_IMAGE_MAX_SIZE_BYTES =
            5L * 1024 * 1024;

    public static final Duration DELIVERY_PROOF_URL_TTL =
            Duration.ofMinutes(15);

    public static final int DELIVERY_FAILURE_NOTE_MAX_LENGTH = 500;

    public static final int WALLET_OPERATION_KEY_MAX_LENGTH = 100;
    public static final int WALLET_MAX_PAGE_SIZE = 100;

    public static final long WALLET_TOP_UP_MIN_AMOUNT_VND = 1_000L;
    public static final long WALLET_TOP_UP_MAX_AMOUNT_VND = 100_000L;

    public static final String WALLET_TOP_UP_OPERATION_KEY_PREFIX =
            "WALLET_TOP_UP:";

    public static final int ASSIGNMENT_COMMISSION_RATE_PERCENT = 20;

    public static final String COMMISSION_HOLD_OPERATION_KEY_PREFIX =
            "COMMISSION:HOLD:";

    public static final String COMMISSION_CAPTURE_OPERATION_KEY_PREFIX =
            "COMMISSION:CAPTURE:";

    public static final String COMMISSION_RELEASE_OPERATION_KEY_PREFIX =
            "COMMISSION:RELEASE:";

    public static final String SETTLEMENT_CREDIT_OPERATION_KEY_PREFIX =
            "SETTLEMENT:CREDIT:";

    public static final int SHIPPER_RATING_MIN_SCORE = 1;
    public static final int SHIPPER_RATING_MAX_SCORE = 5;
    public static final int SHIPPER_RATING_COMMENT_MAX_LENGTH = 1_000;

    public static final int SHIPPER_RATING_MAX_PAGE_SIZE = 100;

    public static final int PAYOUT_BANK_BIN_MAX_LENGTH = 20;
    public static final int PAYOUT_ACCOUNT_NUMBER_MAX_LENGTH = 50;
    public static final int PAYOUT_ACCOUNT_NAME_MAX_LENGTH = 255;
    public static final int PAYOUT_MASKED_ACCOUNT_NUMBER_MAX_LENGTH = 32;
    public static final int PAYOUT_ENCRYPTION_KEY_ID_MAX_LENGTH = 50;
    public static final int PAYOUT_CIPHERTEXT_MAX_LENGTH = 1_024;
    public static final int PAYOUT_PROVIDER_REFERENCE_MAX_LENGTH = 100;
    public static final int PAYOUT_PROVIDER_ID_MAX_LENGTH = 100;
    public static final int WITHDRAWAL_MAX_PAGE_SIZE = 100;
    public static final int WITHDRAWAL_IDEMPOTENCY_KEY_MAX_LENGTH = 100;

    public static final String WITHDRAWAL_HOLD_OPERATION_KEY_PREFIX =
            "WITHDRAWAL:HOLD:";

    public static final String WITHDRAWAL_CAPTURE_OPERATION_KEY_PREFIX =
            "WITHDRAWAL:CAPTURE:";

    public static final String WITHDRAWAL_RELEASE_OPERATION_KEY_PREFIX =
            "WITHDRAWAL:RELEASE:";

    public static final int NOTIFICATION_TITLE_MAX_LENGTH = 255;
    public static final int NOTIFICATION_BODY_MAX_LENGTH = 1_000;
    public static final int NOTIFICATION_RECENT_LIMIT = 10;

    public static final Duration DELIVERY_TRACKING_LOCATION_TTL =
            Duration.ofSeconds(45);

    public static final Duration DELIVERY_TRACKING_SESSION_TTL =
            Duration.ofSeconds(30);

    public static final Duration DELIVERY_TRACKING_PUBLISH_INTERVAL =
            Duration.ofSeconds(5);

    public static final Duration DELIVERY_TRACKING_MAX_CAPTURE_AGE =
            Duration.ofSeconds(45);

    public static final Duration DELIVERY_TRACKING_MAX_FUTURE_SKEW =
            Duration.ofSeconds(10);

    public static final double DELIVERY_TRACKING_MIN_PUBLISH_DISTANCE_METERS =
            20.0;

    public static final int DELIVERY_TRACKING_CAS_MAX_ATTEMPTS = 5;

    public static final String DELIVERY_TRACKING_SESSION_KEY_PREFIX =
            "delivery:tracking:session:";

    public static final String DELIVERY_TRACKING_LOCATION_KEY_PREFIX =
            "delivery:tracking:location:";

    public static final int SHIPPER_AVAILABILITY_MAX_PAGE_SIZE = 100;

    public static final int REGISTER_CAS_MAX_ATTEMPTS = 5;

    public static final int ACCOUNT_SEARCH_MAX_PAGE_SIZE = 100;

    public static final int ACCOUNT_SEARCH_KEYWORD_MAX_LENGTH = 100;

}
