package com.project.order_and_delivery_management.realtime.internal.model;

import com.project.order_and_delivery_management.core.constant.AuthDomain;

public record RealtimeRecipientKey(
        AuthDomain domain,
        Long subjectId
) {

    public RealtimeRecipientKey {
        if (domain == null) {
            throw new IllegalArgumentException(
                    "Realtime recipient domain is required"
            );
        }

        if (subjectId == null || subjectId <= 0) {
            throw new IllegalArgumentException(
                    "Realtime recipient subject ID must be greater than zero"
            );
        }
    }

    public static RealtimeRecipientKey of(
            AuthDomain domain,
            Long subjectId
    ) {
        return new RealtimeRecipientKey(domain, subjectId);
    }

    public String value() {
        return domain.name() + ":" + subjectId;
    }
}