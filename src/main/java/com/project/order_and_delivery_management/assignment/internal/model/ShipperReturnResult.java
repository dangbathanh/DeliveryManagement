package com.project.order_and_delivery_management.assignment.internal.model;

import com.project.order_and_delivery_management.assignment.api.dto.response.ShipperReturnResponse;

public record ShipperReturnResult(
        ShipperReturnResponse response,
        boolean newlyRecorded
) {
}