package com.project.order_and_delivery_management.tracking.internal.util;

import com.project.order_and_delivery_management.core.constant.BaseConstant;

public final class DeliveryTrackingRedisKeyFactory {

    private DeliveryTrackingRedisKeyFactory() {
    }

    public static String sessionKey(Long assignmentId) {
        validateAssignmentId(assignmentId);
        return BaseConstant.DELIVERY_TRACKING_SESSION_KEY_PREFIX
                + assignmentId;
    }

    public static String locationKey(Long assignmentId) {
        validateAssignmentId(assignmentId);
        return BaseConstant.DELIVERY_TRACKING_LOCATION_KEY_PREFIX
                + assignmentId;
    }

    private static void validateAssignmentId(Long assignmentId) {
        if (assignmentId == null || assignmentId <= 0) {
            throw new IllegalArgumentException(
                    "Assignment ID must be greater than zero"
            );
        }
    }
}