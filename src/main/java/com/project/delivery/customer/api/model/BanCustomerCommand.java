package com.project.delivery.customer.api.model;

public record BanCustomerCommand(
        Long customerId,
        Long adminId,
        String reason
) {
}
