package com.project.delivery.core.config;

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
        return Optional.ofNullable(
                        SecurityContextHolder.getContext()
                                .getAuthentication()
                )
                .filter(Authentication::isAuthenticated)
                .filter(authentication ->
                        !(authentication
                                instanceof AnonymousAuthenticationToken)
                )
                .map(Authentication::getName)
                .or(() -> Optional.of("SYSTEM"));
    }
}
