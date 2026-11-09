package com.project.delivery.assignment.internal.model;

import com.project.delivery.assignment.api.dto.response.ShipperReturnResponse;

public record ShipperReturnResult(
        ShipperReturnResponse response,
        boolean newlyRecorded
) {
}