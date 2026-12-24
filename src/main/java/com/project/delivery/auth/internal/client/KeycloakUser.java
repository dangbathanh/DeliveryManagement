package com.project.delivery.auth.internal.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record KeycloakUser(
        String id,
        boolean enabled,
        Long createdTimestamp,
        Map<String, List<String>> attributes
) {

    public static final String ACCOUNT_ID_ATTRIBUTE = "account_id";

    public boolean isLinkedToAccount() {
        return attributes != null && attributes.containsKey(ACCOUNT_ID_ATTRIBUTE);
    }
}
