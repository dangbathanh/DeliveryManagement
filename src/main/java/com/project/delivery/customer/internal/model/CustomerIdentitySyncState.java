package com.project.delivery.customer.internal.model;

public record CustomerIdentitySyncState(
        Long customerId,
        String keycloakUserId,
        boolean loginAllowed
) {
}
