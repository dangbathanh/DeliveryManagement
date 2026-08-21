package com.project.order_and_delivery_management.location.internal.util;

import static com.project.order_and_delivery_management.core.constant.BaseConstant.*;

public final class ShipperLocationRedisKeyFactory {

    private ShipperLocationRedisKeyFactory() {
    }

    public static String candidateGeoKey() {
        return CANDIDATE_GEO_KEY;
    }

    public static String candidateDataKey(Long shipperId) {
        validateShipperId(shipperId);

        return CANDIDATE_DATA_KEY_PREFIX + shipperId;
    }

    public static String candidateMember(Long shipperId) {
        validateShipperId(shipperId);

        return shipperId.toString();
    }

    private static void validateShipperId(Long shipperId) {
        if (shipperId == null || shipperId <= 0) {
            throw new IllegalArgumentException(
                    "Shipper ID must be greater than zero"
            );
        }
    }
}