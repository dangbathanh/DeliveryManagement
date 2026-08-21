package com.project.order_and_delivery_management.core.config;

import com.project.order_and_delivery_management.core.security.JwtClaims;
import lombok.NonNull;
import org.springframework.data.domain.AuditorAware;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class AuditorAwareImpl implements AuditorAware<String> {

    @Override
    @NonNull
    public Optional<String> getCurrentAuditor() {
        return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
                .filter(Authentication::isAuthenticated)
                .filter(authentication -> !(authentication instanceof AnonymousAuthenticationToken))
                .map(this::resolveAuditor)
                .or(() -> Optional.of("SYSTEM"));
    }

    private String resolveAuditor(Authentication authentication) {
        if (authentication.getPrincipal() instanceof JwtClaims claims) {
            return claims.domain().name() + ":" + claims.subjectId();
        }

        return authentication.getName();
    }
}
