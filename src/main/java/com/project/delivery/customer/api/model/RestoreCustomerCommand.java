package com.project.delivery.customer.api.model;

public record RestoreCustomerCommand(
        Long customerId,
        Long adminId
) {
}
