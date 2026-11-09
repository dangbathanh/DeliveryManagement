package com.project.delivery.customer.api.model;

import java.time.Instant;

public record SuspendCustomerCommand(
        Long customerId,
        Long adminId,
        String reason,
        Instant suspendedUntil
) {
}
