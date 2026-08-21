package com.project.order_and_delivery_management.user.internal.constant;

import java.time.Duration;

public class UserConstant {
    private UserConstant() {
    }

    public static final String TEMP_PREFIX = "temp/shipper-profile/images/";
    public static final String FINAL_PREFIX = "shipper-profile/images/";
    public static final long SHIPPER_PROFILE_IMAGE_MAX_SIZE_BYTES = 5L * 1024 * 1024;
    public static final int SIGNATURE_LENGTH = 8;
    public static final int SHIPPER_REGISTRATION_MAX_PAGE_SIZE = 100;
    public static final Duration SHIPPER_PROFILE_PRESIGNED_GET_TTL =
            Duration.ofMinutes(15);

}
