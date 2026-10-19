package com.project.order_and_delivery_management.realtime.internal.security;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.security.JwtClaims;
import com.project.order_and_delivery_management.realtime.internal.model.RealtimeRecipientKey;

import java.security.Principal;

public record RealtimePrincipal(
        Long subjectId,
        AuthDomain domain
) implements Principal {

    public RealtimePrincipal {
        if (subjectId == null || subjectId <= 0) {
            throw new IllegalArgumentException(
                    "Realtime principal subject ID must be greater than zero"
            );
        }

        if (domain == null) {
            throw new IllegalArgumentException(
                    "Realtime principal domain is required"
            );
        }
    }

    public static RealtimePrincipal from(
            JwtClaims claims
    ) {
        if (claims == null) {
            throw new IllegalArgumentException(
                    "JWT claims are required"
            );
        }

        return new RealtimePrincipal(
                claims.subjectId(),
                claims.domain()
        );
    }

    @Override
    public String getName() {
        return RealtimeRecipientKey
                .of(domain, subjectId)
                .value();
    }
}