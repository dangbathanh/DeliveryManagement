package com.project.delivery.realtime.internal.model;

import com.project.delivery.core.constant.AccountType;

public record RealtimeRecipientKey(
        AccountType domain,
        Long subjectId
) {

    public RealtimeRecipientKey {
        if (domain == null) {
            throw new IllegalArgumentException(
                    "Realtime recipient accountType is required"
            );
        }

        if (subjectId == null || subjectId <= 0) {
            throw new IllegalArgumentException(
                    "Realtime recipient subject ID must be greater than zero"
            );
        }
    }

    public static RealtimeRecipientKey of(
            AccountType domain,
            Long subjectId
    ) {
        return new RealtimeRecipientKey(domain, subjectId);
    }

    public String value() {
        return domain.name() + ":" + subjectId;
    }
}